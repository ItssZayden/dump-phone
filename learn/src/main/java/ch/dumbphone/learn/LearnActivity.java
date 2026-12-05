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
import ch.dumbphone.core.journal.WeekBars;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Lesson;
import ch.dumbphone.core.learn.Levels;
import ch.dumbphone.core.learn.Session;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.FlameView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.GoalDialog;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Apprendre, left of home: the game's state (the streak and its flame, the day's goal, the level) above the
 * language courses, each at its next lesson, and the decks of cards, each saying how many cards wait today.
 */
public class LearnActivity extends ThemedActivity {
    /** What the screen shows, read off the main thread. */
    private static final class Home {
        final LearnProgress progress = LearnStore.progress();
        final int goal = LearnStore.goal();
        final long today = LearnStore.today();
        final List<File> decks = LearnStore.decks();
        final List<String> waiting = new ArrayList<>();
        final List<File> courses = LearnStore.courses();
        /** Under each course: the lesson it is at, or that it is finished. */
        final List<String> lessons = new ArrayList<>();

        Home() {
            for (File deck : decks) waiting.add(Session.waiting(LearnStore.cards(deck), LearnStore.states(deck), today));
            for (File course : courses) lessons.add(lessonOf(course));
        }

        private static String lessonOf(File course) {
            int count = Lesson.count(LearnStore.cards(course));
            int done = LearnStore.lessonsDone(course);
            return done >= count ? "Terminé  ·  " + count + " leçons" : Lesson.title(done, count);
        }
    }

    private LinearLayout content;

    public static void open(Context context) {
        context.startActivity(new Intent(context, LearnActivity.class));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        exitWith(Slides.FROM_LEFT, Slides.TO_RIGHT);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(Ui.largeTitle(this, "Apprendre"));
        content = Ui.column(this);
        page.addView(content, Ui.matchWidth());
    }

    @Override protected void onShow() {
        Async.load(Home::new, this::show);
    }

    /** Apprendre sits left of home: a swipe to the right goes back. */
    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(swipe, Swipe.RIGHT);
    }

    private void show(Home home) {
        content.removeAllViews();
        content.addView(gameCard(home), Ui.matchWidth());
        content.addView(Ui.gap(this, 24));
        content.addView(Ui.caption(this, "Langues"));
        content.addView(Ui.gap(this, 8));
        addCoursesOrHint(home);
        content.addView(Ui.gap(this, 14));
        content.addView(Ui.caption(this, "Paquets de cartes"));
        content.addView(Ui.gap(this, 8));
        addHintIfEmpty(home.decks);
        for (int i = 0; i < home.decks.size(); i++) addDeck(home.decks.get(i), home.waiting.get(i));
        content.addView(Ui.gap(this, 8));
        content.addView(Ui.actionButton(this, "+  Nouveau paquet", v -> askDeckName()), Ui.matchWidth());
    }

    private void addCoursesOrHint(Home home) {
        if (home.courses.isEmpty()) content.addView(Ui.text(this, "Copiez des cours dans le dossier Apprendre/Langues "
                + "(une phrase par ligne : français, tabulation, traduction).", 15, Font.REGULAR, Palette.SECONDARY));
        for (int i = 0; i < home.courses.size(); i++) addCourse(home.courses.get(i), home.lessons.get(i));
    }

    /** A finished course opens nothing: its sentences live on in the cards. */
    private void addCourse(final File course, final String lesson) {
        addCard(LearnStore.name(course), lesson, v -> openLesson(course, lesson));
    }

    private void openLesson(File course, String lesson) {
        if (lesson.startsWith("Leçon")) LessonActivity.open(this, course);
    }

    private void addHintIfEmpty(List<File> decks) {
        if (decks.isEmpty()) content.addView(Ui.text(this, "Créez un paquet, ou copiez des fichiers de cartes "
                + "(une carte par ligne : question, tabulation, réponse) dans le dossier Apprendre/Cartes.", 15,
                Font.REGULAR, Palette.SECONDARY));
    }

    private LinearLayout card() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        int pad = Ui.dp(this, 18);
        card.setPadding(pad, pad, pad, pad);
        return card;
    }

    /** The streak with its flame and the freezes in reserve; the day's goal (tap to change it); the level. */
    private View gameCard(final Home home) {
        LinearLayout card = card();
        card.addView(streakRow(home), Ui.matchWidth());
        card.addView(Ui.gap(this, 18));
        card.addView(measure(home.progress.goalLabel(home.today, home.goal), "Objectif : " + home.goal + " cartes par jour",
                home.progress.goalShare(home.today, home.goal)), Ui.matchWidth());
        card.addView(Ui.gap(this, 16));
        card.addView(measure("Niveau " + Levels.level(home.progress.points), Levels.toNext(home.progress.points),
                Levels.share(home.progress.points)), Ui.matchWidth());
        card.setOnClickListener(v -> chooseGoal());
        return card;
    }

    private View streakRow(Home home) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        FlameView flame = new FlameView(this);
        flame.setLit(home.progress.lit(home.today));
        row.addView(flame, new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 36)));
        TextView days = Ui.text(this, WeekBars.counted(home.progress.streak(home.today), "Pas de série", "1 jour", " jours"),
                26, Font.LIGHT, Palette.LABEL);
        days.setPadding(Ui.dp(this, 12), 0, 0, 0);
        row.addView(days, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(Ui.text(this, "Gels : " + home.progress.freezes, 13, Font.MEDIUM, Palette.SECONDARY));
        return row;
    }

    /** Two notes over a thin bar: what is measured on the left, what is left to do on the right. */
    private View measure(String left, String right, double share) {
        LinearLayout block = Ui.column(this);
        LinearLayout notes = new LinearLayout(this);
        notes.addView(Ui.text(this, left, 15, Font.MEDIUM, Palette.LABEL), new LinearLayout.LayoutParams(0, -2, 1f));
        notes.addView(Ui.text(this, right, 13, Font.REGULAR, Palette.SECONDARY));
        block.addView(notes, Ui.matchWidth());
        block.addView(Ui.gap(this, 8));
        ProgressLine line = new ProgressLine(this);
        line.setProgress(share);
        block.addView(line, Ui.matchWidth());
        return block;
    }

    private void chooseGoal() {
        GoalDialog.show(this, "Objectif du jour", LearnStore.GOALS, " cartes par jour", this::saveGoal);
    }

    private void saveGoal(int cards) {
        LearnStore.saveGoal(cards);
        LearnStore.saveProgress(LearnStore.progress().goalChanged(LearnStore.today(), cards));
        onShow();
    }

    private void addDeck(final File deck, String waiting) {
        addCard(LearnStore.name(deck), waiting, v -> DeckActivity.open(this, deck));
    }

    /** A deck or a course: its name, and a line about what waits in it. */
    private void addCard(String name, String note, View.OnClickListener open) {
        LinearLayout card = card();
        card.addView(Ui.text(this, name, 20, Font.BOLD, Palette.LABEL));
        card.addView(Ui.gap(this, 6));
        card.addView(Ui.text(this, note, 13, Font.MEDIUM, Palette.SECONDARY));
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
