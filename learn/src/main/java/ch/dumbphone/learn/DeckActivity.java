package ch.dumbphone.learn;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.Lists;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.CardState;
import ch.dumbphone.core.learn.Choice;
import ch.dumbphone.core.learn.Match;
import ch.dumbphone.core.learn.Session;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * One deck: review what waits today, or play with its cards (multiple choice, matching); add a card, change or
 * delete one (tap it), or delete the deck.
 */
public class DeckActivity extends ThemedActivity {
    static final String EXTRA_DECK = "deck";

    private File deck;
    private List<Card> cards;
    private LinearLayout content;

    static void open(Context context, File deck) {
        context.startActivity(new Intent(context, DeckActivity.class).putExtra(EXTRA_DECK, deck.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        deck = new File(getIntent().getStringExtra(EXTRA_DECK));
        exitWith(Slides.FROM_LEFT, Slides.TO_RIGHT);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(Ui.largeTitle(this, LearnStore.name(deck)));
        content = Ui.column(this);
        page.addView(content, Ui.matchWidth());
    }

    @Override protected void onShow() {
        cards = LearnStore.cards(deck);
        Map<String, CardState> states = LearnStore.states(deck);
        long today = LearnStore.today();
        content.removeAllViews();
        content.addView(Ui.row(this, Ui.tile(this, String.valueOf(cards.size()), "cartes"),
                Ui.tile(this, String.valueOf(Session.today(cards, states, today, 0).size()), "à revoir"),
                Ui.tile(this, String.valueOf(unseen(states)), "nouvelles")), Ui.matchWidth());
        content.addView(Ui.gap(this, 12));
        String waiting = Session.waiting(cards, states, today);
        content.addView(Ui.primaryButton(this, "Réviser  ·  " + waiting, v -> review()), Ui.matchWidth());
        content.addView(Ui.gap(this, 10));
        content.addView(modes(), Ui.matchWidth());
        content.addView(Ui.gap(this, 20));
        content.addView(listTitle(), Ui.matchWidth());
        for (int i = 0; i < cards.size(); i++) content.addView(row(i), Ui.matchWidth());
        content.addView(Ui.gap(this, 24));
        content.addView(Ui.actionButton(this, "Supprimer le paquet", v -> confirmDelete()), Ui.matchWidth());
    }

    /** Cards never reviewed yet. */
    private int unseen(Map<String, CardState> states) {
        int count = 0;
        for (Card card : cards) count += states.containsKey(card.front) ? 0 : 1;
        return count;
    }

    /** The games, as chips. */
    private View modes() {
        TextView quiz = Ui.chip(this, "Choix multiple", false);
        quiz.setOnClickListener(v -> play(Choice.quiz(cards, new Random()).isEmpty(), () -> QuizActivity.open(this, deck)));
        TextView match = Ui.chip(this, "Associer", false);
        match.setOnClickListener(v -> play(Match.of(cards, new Random()).fronts.isEmpty(), () -> MatchActivity.open(this, deck)));
        LinearLayout row = new LinearLayout(this);
        row.addView(quiz);
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = Ui.dp(this, 8);
        row.addView(match, gap);
        return row;
    }

    /** "12 cartes" on the left, "+ Nouvelle carte" on the right. */
    private View listTitle() {
        LinearLayout title = new LinearLayout(this);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.addView(Ui.caption(this, Session.count(cards.size())), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView add = Ui.text(this, "+ Nouvelle carte", 13, Font.MEDIUM, Palette.ACCENT);
        add.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), 0, Ui.dp(this, 10));
        add.setOnClickListener(v -> addCard());
        title.addView(add);
        return title;
    }

    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(swipe, Swipe.RIGHT);
    }

    private void review() {
        List<Card> session = Session.today(cards, LearnStore.states(deck), LearnStore.today(), LearnStore.NEW_A_DAY);
        if (session.isEmpty()) Toast.makeText(this, "Rien à réviser aujourd'hui", Toast.LENGTH_SHORT).show();
        else ReviewActivity.open(this, deck);
    }

    /** A game needs at least two cards with different answers. */
    private void play(boolean empty, Runnable start) {
        if (empty) Toast.makeText(this, "Il faut au moins deux cartes aux réponses différentes", Toast.LENGTH_SHORT).show();
        else start.run();
    }

    private View row(final int index) {
        LinearLayout row = Ui.column(this);
        row.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        row.setBackground(Ui.pressable(this));
        row.addView(Ui.text(this, cards.get(index).front, 15, Font.MEDIUM, Palette.LABEL));
        row.addView(Ui.gap(this, 3));
        row.addView(Ui.text(this, cards.get(index).back, 12, Font.REGULAR, Palette.SECONDARY));
        row.setOnClickListener(v -> editCard(index));
        return row;
    }

    private void addCard() {
        cardDialog("Nouvelle carte", new Card("", ""), -1).show();
    }

    /** An existing card can also be deleted. */
    private void editCard(final int index) {
        cardDialog("Carte", cards.get(index), index)
                .setNeutralButton("Supprimer", (d, w) -> saveAll(Lists.without(cards, index)))
                .show();
    }

    /** A card's two sides in a dialog; {@code index} is -1 for a new card. */
    private AlertDialog.Builder cardDialog(String title, Card card, final int index) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(this, Palette.dialogTheme());
        final EditText front = field(dialog, "Question", card.front);
        final EditText back = field(dialog, "Réponse", card.back);
        LinearLayout fields = Ui.column(dialog.getContext());
        fields.addView(front);
        fields.addView(back);
        return dialog.setTitle(title)
                .setView(fields)
                .setPositiveButton("Enregistrer", (d, w) -> saveCard(index, text(front), text(back)))
                .setNegativeButton("Annuler", null);
    }

    private static EditText field(AlertDialog.Builder dialog, String hint, String value) {
        EditText field = Ui.dialogField(dialog);
        field.setHint(hint);
        field.setText(value);
        return field;
    }

    private static String text(EditText field) {
        return field.getText().toString().trim();
    }

    /** A card needs both sides. */
    private void saveCard(int index, String front, String back) {
        if (front.isEmpty() || back.isEmpty()) return;
        saveAll(withCard(index, front, back));
    }

    /** The cards with this one added, or put in place of the one changed, which keeps what it remembered. */
    private List<Card> withCard(int index, String front, String back) {
        List<Card> next = new ArrayList<>(cards);
        if (index < 0) next.add(new Card(front, back)); else next.set(index, renamed(cards.get(index).front, front, back));
        return next;
    }

    private Card renamed(String oldFront, String front, String back) {
        Map<String, CardState> states = LearnStore.states(deck);
        CardState kept = states.remove(oldFront);
        if (kept != null) states.put(front, kept);
        LearnStore.saveStates(deck, states);
        return new Card(front, back);
    }

    private void saveAll(List<Card> next) {
        LearnStore.saveCards(deck, next);
        onShow();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Supprimer le paquet ?")
                .setMessage(Session.deletion(LearnStore.name(deck), cards.size()))
                .setPositiveButton("Supprimer", (d, w) -> deleteDeck())
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void deleteDeck() {
        LearnStore.delete(deck);
        finish();
    }
}
