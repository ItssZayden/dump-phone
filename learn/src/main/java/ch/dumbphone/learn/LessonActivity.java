package ch.dumbphone.learn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.Exercise;
import ch.dumbphone.core.learn.Grade;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Lesson;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import ch.dumbphone.ui.WrapLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * One lesson of a language course: first its new sentences, each with its French; then exercises about them
 * (put the words of a translation in order; find the missing word). A wrong answer shows the right one, comes
 * back at the end of the lesson, and its sentence joins the cards of that language.
 */
public class LessonActivity extends ThemedActivity {
    static final String EXTRA_COURSE = "course";

    private File course;
    private int index;
    private Lesson lesson;
    /** The exercises still to do; a wrong one is added again at the end. */
    private List<Exercise> queue;
    private int at;
    private final List<String> picked = new ArrayList<>();
    private LearnProgress progress;
    private int pointsAtStart;
    private LinearLayout page;

    static void open(Context context, File course) {
        context.startActivity(new Intent(context, LessonActivity.class).putExtra(EXTRA_COURSE, course.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        course = new File(getIntent().getStringExtra(EXTRA_COURSE));
        index = LearnStore.lessonsDone(course);
        lesson = Lesson.of(LearnStore.cards(course), index);
        queue = new ArrayList<>(lesson.exercises);
        progress = LearnStore.progress();
        pointsAtStart = progress.points;
        page = Ui.column(this);
        int side = Ui.dp(this, 24);
        page.setPadding(side, Ui.dp(this, 16), side, Ui.dp(this, 20));
        setContentView(page);
        present(0);
    }

    // --- the new sentences

    /** Shows the new sentences one by one, then starts the exercises. */
    private void present(final int which) {
        if (which >= lesson.fresh.size()) {
            ask();
            return;
        }
        Card phrase = lesson.fresh.get(which);
        screen("Nouvelle phrase  ·  " + (which + 1) + " / " + lesson.fresh.size(),
                column(big(phrase.back, Palette.LABEL), big(phrase.front, Palette.SECONDARY)),
                Ui.actionButton(this, "Suivant", v -> present(which + 1)));
    }

    // --- the exercises

    private void ask() {
        picked.clear();
        if (at >= queue.size()) finishLesson(); else showExercise();
    }

    private void showExercise() {
        Exercise exercise = queue.get(at);
        if (exercise.kind == Exercise.Kind.BUILD) showBuild(exercise); else showGap(exercise);
    }

    /** The French sentence, the words picked so far, the words to pick from, and "Vérifier". */
    private void showBuild(final Exercise exercise) {
        screen(place() + "Traduisez", column(big(exercise.prompt, Palette.LABEL), answerLine(), choices(exercise)),
                Ui.actionButton(this, "Vérifier", v -> check(exercise)));
    }

    /** The sentence with its hole and the words to pick from: one tap answers. */
    private void showGap(Exercise exercise) {
        screen(place() + "Trouvez le mot qui manque", column(big(exercise.prompt, Palette.LABEL), choices(exercise)),
                Ui.gap(this, 1));
    }

    private String place() {
        return (at + 1) + " / " + queue.size() + "  ·  ";
    }

    /** The words picked so far; a tap takes the last one back. */
    private View answerLine() {
        TextView line = big(joined(picked), Palette.ACCENT);
        line.setMinHeight(Ui.dp(this, 72));
        line.setOnClickListener(v -> unpick());
        return line;
    }

    private static String joined(List<String> words) {
        StringBuilder text = new StringBuilder();
        for (String word : words) text.append(text.length() > 0 ? " " : "").append(word);
        return text.toString();
    }

    private void unpick() {
        if (!picked.isEmpty()) picked.remove(picked.size() - 1);
        showExercise();
    }

    /** One chip per word to choose from; a word already picked is no longer offered. */
    private View choices(final Exercise exercise) {
        WrapLayout chips = new WrapLayout(this, 8);
        List<String> left = new ArrayList<>(exercise.choices);
        for (String word : picked) left.remove(word);
        for (final String word : left) chips.addView(chip(word, v -> pick(exercise, word)));
        return chips;
    }

    private View chip(String word, View.OnClickListener action) {
        TextView chip = Ui.text(this, word, 18, Font.REGULAR, Palette.LABEL);
        int pad = Ui.dp(this, 12);
        chip.setPadding(pad + pad / 2, pad, pad + pad / 2, pad);
        chip.setBackground(Ui.card(this));
        chip.setOnClickListener(action);
        return chip;
    }

    /** In a sentence to build, words add up until "Vérifier"; a missing word is answered by one tap. */
    private void pick(Exercise exercise, String word) {
        picked.add(word);
        if (exercise.kind == Exercise.Kind.GAP) check(exercise); else showExercise();
    }

    private void check(Exercise exercise) {
        if (exercise.isRight(picked)) right(exercise); else wrong(exercise);
    }

    /** A right answer counts for the day like a card known. */
    private void right(Exercise exercise) {
        progress = progress.answered(LearnStore.today(), Grade.GOOD, LearnStore.goal());
        LearnStore.saveProgress(progress);
        verdict("Juste", exercise);
    }

    private void wrong(Exercise exercise) {
        queue.add(exercise);
        LearnStore.addMistake(course, exercise.phrase);
        verdict("Pas tout à fait", exercise);
    }

    /** Says whether the answer was right, with the whole sentence and its French either way. */
    private void verdict(String word, Exercise exercise) {
        at++;
        screen(word, column(big(exercise.answer(), Palette.ACCENT), big(exercise.phrase.front, Palette.SECONDARY)),
                Ui.actionButton(this, "Continuer", v -> ask()));
    }

    private void finishLesson() {
        LearnStore.saveLessonsDone(course, index + 1);
        SessionEnd.show(this, page, progress, pointsAtStart);
    }

    // --- layout

    /**
     * A caption on top, the content in the middle (scrolling when long), one action at the bottom. Views keep
     * their own size: an empty view given "as high as its content" would take all the room there is.
     */
    private void screen(String caption, View content, View action) {
        page.removeAllViews();
        page.addView(Ui.text(this, caption, 13, Font.MEDIUM, Palette.SECONDARY));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(action);
    }

    private LinearLayout column(View... views) {
        LinearLayout column = Ui.column(this);
        column.setGravity(Gravity.CENTER_VERTICAL);
        for (View view : views) column.addView(view);
        return column;
    }

    private TextView big(String text, int color) {
        return SessionEnd.centred(this, text, 24, Font.LIGHT, color);
    }
}
