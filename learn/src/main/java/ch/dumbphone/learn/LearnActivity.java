package ch.dumbphone.learn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.learn.Pronunciation;
import ch.dumbphone.core.learn.Session;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.Tabs;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Apprendre, left of home: the game's state (the streak and its flame, the day's goal, the level) above two tabs.
 * "Langues" holds the language courses, lesson after lesson, each with how far it is, and the guide to how a
 * course is said when it has one. "Cartes" holds the decks of
 * cards, each saying how many cards wait today; a deck is reviewed, quizzed or matched.
 */
public class LearnActivity extends ThemedActivity {
    /** What the screen shows, read off the main thread. */
    private static final class Home {
        final GameCard.State game;
        final long today = LearnStore.today();
        final List<File> decks = LearnStore.decks();
        final List<String> waiting = new ArrayList<>();
        final Courses courses = new Courses();

        Home(Activity activity) {
            game = new GameCard.State(activity);
            for (File deck : decks) waiting.add(Session.waiting(LearnStore.cards(deck), LearnStore.states(deck), today));
        }
    }

    private static final int LANGUAGES = 0;
    /** The tab shown, kept while the launcher lives. */
    private static int tab = LANGUAGES;

    private LinearLayout game;
    private Tabs tabs;
    private LinearLayout content;
    private Home home;

    public static void open(Context context) {
        context.startActivity(new Intent(context, LearnActivity.class));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        exitWith(Slides.FROM_LEFT, Slides.TO_RIGHT);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(Ui.largeTitle(this, "Apprendre"));
        game = Ui.column(this);
        page.addView(game, Ui.matchWidth());
        page.addView(Ui.gap(this, 20));
        tabs = Tabs.of(this, this::changeTab, "Langues", "Cartes");
        tabs.select(tab);
        page.addView(tabs, Ui.matchWidth());
        page.addView(Ui.gap(this, 14));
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

    private void changeTab() {
        tab = tabs.selected();
        showTab();
    }

    private void showTab() {
        content.removeAllViews();
        if (tab == LANGUAGES) showCourses(); else showDecks();
    }

    private void showCourses() {
        addHintIf(home.courses.files.isEmpty(), "Copiez des cours dans le dossier Apprendre/Langues "
                + "(une phrase par ligne : français, tabulation, traduction).");
        for (int i = 0; i < home.courses.files.size(); i++) addCourse(i);
        addGuides();
    }

    private void addGuides() {
        for (File course : home.courses.files) addSounds(LearnStore.name(course));
    }

    /** A course said otherwise than it is written has a guide to its sounds. */
    private void addSounds(final String course) {
        if (Pronunciation.of(course) == null) return;
        add(Screen.card(this, "Prononciation", course + " : les lettres et leurs sons"), v -> SoundsActivity.open(this, course));
    }

    private void showDecks() {
        addHintIf(home.decks.isEmpty(), "Créez un paquet, ou copiez des fichiers de cartes "
                + "(une carte par ligne : question, tabulation, réponse) dans le dossier Apprendre/Cartes.");
        for (int i = 0; i < home.decks.size(); i++) addDeck(home.decks.get(i), home.waiting.get(i));
        content.addView(Ui.actionButton(this, "+  Nouveau paquet", v -> askDeckName()), Ui.matchWidth());
    }

    /** A finished course opens nothing: its sentences live on in the cards. */
    private void addCourse(int i) {
        final File course = home.courses.files.get(i);
        final String lesson = home.courses.lessons.get(i);
        add(home.courses.card(this, i), v -> openLesson(course, lesson));
    }

    private void openLesson(File course, String lesson) {
        if (lesson.startsWith("Leçon")) LessonActivity.open(this, course);
    }

    private void addHintIf(boolean empty, String hint) {
        if (!empty) return;
        content.addView(Ui.text(this, hint, 15, Font.REGULAR, Palette.SECONDARY));
        content.addView(Ui.gap(this, 10));
    }

    private void addDeck(final File deck, String waiting) {
        add(Screen.card(this, LearnStore.name(deck), waiting), v -> DeckActivity.open(this, deck));
    }

    private void add(LinearLayout card, View.OnClickListener open) {
        card.setOnClickListener(open);
        content.addView(card, Ui.matchWidth());
        content.addView(Ui.gap(this, 10));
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
