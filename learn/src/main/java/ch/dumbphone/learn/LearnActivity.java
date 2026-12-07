package ch.dumbphone.learn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.CardState;
import ch.dumbphone.core.learn.Pronunciation;
import ch.dumbphone.core.learn.Session;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Apprendre, left of home: the game's card (the streak and its flame, the level, the day's goals), then the language
 * courses as tiles, each with how far it is, and the guide to how a course is said when it has one; then the decks
 * of cards, each saying how many cards wait today. A deck is reviewed, quizzed or matched.
 */
public class LearnActivity extends ThemedActivity {
    /** What the screen shows, read off the main thread. */
    private static final class Home {
        final GameCard.State game;
        final long today = LearnStore.today();
        final List<File> decks = LearnStore.decks();
        final List<String> waiting = new ArrayList<>();
        final List<Integer> due = new ArrayList<>();
        final Courses courses = new Courses();

        Home(Activity activity) {
            game = new GameCard.State(activity);
            for (File deck : decks) add(LearnStore.cards(deck), LearnStore.states(deck));
        }

        /** Under a deck: how many cards and what waits; on its badge, the cards due today. */
        private void add(List<Card> cards, Map<String, CardState> states) {
            waiting.add(Session.count(cards.size()) + "  ·  " + Session.waiting(cards, states, today).toLowerCase(Locale.FRENCH));
            due.add(Session.today(cards, states, today, 0).size());
        }
    }

    private LinearLayout game;
    private LinearLayout content;
    private Home home;

    public static void open(Context context) {
        context.startActivity(new Intent(context, LearnActivity.class));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        exitWith(Slides.FROM_LEFT, Slides.TO_RIGHT);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(header(), Ui.matchWidth());
        game = Ui.column(this);
        page.addView(game, Ui.matchWidth());
        page.addView(Ui.gap(this, 16));
        content = Ui.column(this);
        page.addView(content, Ui.matchWidth());
    }

    @Override protected void onShow() {
        Async.load(() -> new Home(this), this::show);
    }

    /** Apprendre sits left of home: a swipe to the right goes back. */
    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(swipe, Swipe.RIGHT);
    }

    private void show(Home shown) {
        home = shown;
        game.removeAllViews();
        game.addView(GameCard.make(this, home.game, this::onShow), Ui.matchWidth());
        showTab();
    }

    private View header() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(Ui.largeTitle(this, "Apprendre"), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView stats = Ui.chip(this, "Stats", false);
        stats.setOnClickListener(v -> StatsActivity.open(this));
        header.addView(stats);
        return header;
    }

    /** The languages as tiles, then the decks as rows. */
    private void showTab() {
        content.removeAllViews();
        showCourses();
        content.addView(Ui.gap(this, 10));
        showDecks();
    }

    private void showCourses() {
        content.addView(Ui.caption(this, "Langues"));
        content.addView(Ui.gap(this, 8));
        addHintIf(home.courses.files.isEmpty(), "Copiez des cours dans le dossier Apprendre/Langues "
                + "(une phrase par ligne : français, tabulation, traduction).");
        for (int first = 0; first < home.courses.files.size(); first += 3) addCourseRow(first);
        addGuides();
    }

    /** Up to three course tiles side by side; a short row keeps empty room so tiles keep one width. */
    private void addCourseRow(int first) {
        View[] tiles = new View[3];
        for (int i = 0; i < 3; i++) tiles[i] = first + i < home.courses.files.size() ? courseTile(first + i) : new View(this);
        content.addView(Ui.row(this, tiles), Ui.matchWidth());
        content.addView(Ui.gap(this, 8));
    }

    private void addGuides() {
        for (File course : home.courses.files) addSounds(LearnStore.name(course));
    }

    /** A course said otherwise than it is written has a guide to its sounds. */
    private void addSounds(final String course) {
        if (Pronunciation.of(course) == null) return;
        addRow("Prononciation", course + " : les lettres et leurs sons", 0, v -> SoundsActivity.open(this, course));
    }

    private void showDecks() {
        LinearLayout title = new LinearLayout(this);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.addView(Ui.caption(this, "Cartes"), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView create = Ui.text(this, "+ Nouveau paquet", 13, Font.MEDIUM, Palette.ACCENT);
        create.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), 0, Ui.dp(this, 10));
        create.setOnClickListener(v -> askDeckName());
        title.addView(create);
        content.addView(title, Ui.matchWidth());
        addHintIf(home.decks.isEmpty(), "Créez un paquet, ou copiez des fichiers de cartes "
                + "(une carte par ligne : question, tabulation, réponse) dans le dossier Apprendre/Cartes.");
        for (int i = 0; i < home.decks.size(); i++) addDeck(home.decks.get(i), home.waiting.get(i), home.due.get(i));
    }

    private void addDeck(final File deck, String waiting, int due) {
        addRow(LearnStore.name(deck), waiting, due, v -> DeckActivity.open(this, deck));
    }

    /** A course as a tile: its name, its lesson, its bar. A finished course opens nothing: its sentences live on in the cards. */
    private View courseTile(int i) {
        final File course = home.courses.files.get(i);
        final String lesson = home.courses.lessons.get(i);
        LinearLayout tile = home.courses.tile(this, i);
        tile.setOnClickListener(v -> openLesson(course, lesson));
        return tile;
    }

    private void openLesson(File course, String lesson) {
        if (lesson.startsWith("Leçon")) LessonActivity.open(this, course);
    }

    private void addHintIf(boolean empty, String hint) {
        if (!empty) return;
        content.addView(Ui.text(this, hint, 15, Font.REGULAR, Palette.SECONDARY));
        content.addView(Ui.gap(this, 10));
    }

    /** A row: a name, a note under it, and a badge with the cards due, if any. */
    private void addRow(String title, String note, int due, View.OnClickListener open) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(this, 56));
        row.setBackground(Ui.pressable(this));
        LinearLayout words = Ui.column(this);
        words.addView(Ui.text(this, title, 15, Font.MEDIUM, Palette.LABEL));
        words.addView(Ui.gap(this, 3));
        words.addView(Ui.text(this, note, 12, Font.REGULAR, Palette.SECONDARY));
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        if (due > 0) row.addView(Ui.badge(this, String.valueOf(due)));
        row.setOnClickListener(open);
        content.addView(row, Ui.matchWidth());
    }

    private void askDeckName() {
        AlertDialog.Builder dialog = new AlertDialog.Builder(this, Palette.dialogTheme());
        final EditText field = Ui.dialogField(dialog);
        field.setSingleLine(true);
        field.setHint("Nom du paquet");
        dialog.setTitle("Nouveau paquet")
                .setView(field)
                .setPositiveButton("Créer", (d, w) -> createDeck(field.getText().toString().trim()))
                .setNegativeButton("Annuler", null)
                .show();
    }

    /** An empty name creates nothing; a name already taken opens that deck. */
    private void createDeck(String name) {
        if (!name.isEmpty()) DeckActivity.open(this, LearnStore.newDeck(name));
    }
}
