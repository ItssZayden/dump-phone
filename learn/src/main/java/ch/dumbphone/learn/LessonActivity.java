package ch.dumbphone.learn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.Exercise;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Lesson;
import ch.dumbphone.core.learn.Pronunciation;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import ch.dumbphone.ui.WrapLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * One lesson of a language course: first its new sentences, each with its French and, for a course that has
 * one, how it is said; then exercises about them (put the words of a translation in order; find the missing word,
 * or how it is written; how a word is said; what a sentence means). A wrong answer shows the right one, comes
 * back at the end of the lesson, and its sentence joins the cards of that language.
 */
public class LessonActivity extends ThemedActivity {
    static final String EXTRA_COURSE = "course";

    private File course;
    /** Null when the course is said like it is written. */
    private Pronunciation pronunciation;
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
        pronunciation = Pronunciation.of(LearnStore.name(course));
        lesson = Lesson.of(LearnStore.cards(course), index, pronunciation);
        queue = new ArrayList<>(lesson.exercises);
        progress = LearnStore.progress();
        pointsAtStart = progress.points;
        page = Screen.page(this);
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
                column(big(phrase.back, Palette.LABEL), said(phrase.back), big(phrase.front, Palette.SECONDARY)),
                Ui.actionButton(this, "Suivant", v -> present(which + 1)));
    }

    // --- the exercises

    private void ask() {
        picked.clear();
        if (at >= queue.size()) finishLesson(); else showExercise();
    }

    private void showExercise() {
        Exercise exercise = queue.get(at);
        if (exercise.kind == Exercise.Kind.BUILD) showBuild(exercise); else showPick(exercise);
    }

    /** The French sentence, the words picked so far, the words to pick from, and "Vérifier". */
    private void showBuild(final Exercise exercise) {
        screen(place() + exercise.kind.question, column(big(exercise.prompt, Palette.LABEL), answerLine(), choices(exercise)),
                Ui.actionButton(this, "Vérifier", v -> check(exercise)));
    }

    /** The sentence (with its hole) or the word, and what to pick from: one tap answers. */
    private void showPick(Exercise exercise) {
        screen(place() + exercise.kind.question, column(big(exercise.prompt, Palette.LABEL), choices(exercise)),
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

    /** In a sentence to build, words add up until "Vérifier"; the other kinds are answered by one tap. */
    private void pick(Exercise exercise, String word) {
        picked.add(word);
        if (exercise.kind == Exercise.Kind.BUILD) showExercise(); else check(exercise);
    }

    private void check(Exercise exercise) {
        if (exercise.isRight(picked)) right(exercise); else wrong(exercise);
    }

    /** A right answer counts for the day like a card known. */
    private void right(Exercise exercise) {
        progress = LearnStore.knew(progress);
        verdict("Juste", exercise);
    }

    private void wrong(Exercise exercise) {
        queue.add(exercise);
        LearnStore.addMistake(course, exercise.phrase);
        verdict("Pas tout à fait", exercise);
    }

    /** Says whether the answer was right, with the whole sentence, how it is said and its French either way. */
    private void verdict(String word, Exercise exercise) {
        at++;
        screen(word, column(big(exercise.answer(), Palette.ACCENT), said(exercise.answer()),
                big(exercise.phrase.front, Palette.SECONDARY)),
                Ui.actionButton(this, "Continuer", v -> ask()));
    }

    private void finishLesson() {
        LearnStore.saveLessonsDone(course, index + 1);
        SessionEnd.show(this, page, progress, pointsAtStart);
    }

    // --- layout

    private void screen(String caption, View content, View action) {
        Screen.fill(this, page, caption, content, action);
    }

    private LinearLayout column(View... views) {
        return Screen.column(this, views);
    }

    /** How the text is said, in brackets; nothing for a course said like it is written. */
    private View said(String text) {
        if (pronunciation == null) return Ui.gap(this, 1);
        return SessionEnd.centred(this, "[ " + pronunciation.respell(text) + " ]", 18, Font.REGULAR, Palette.SECONDARY);
    }

    private TextView big(String text, int color) {
        return Screen.big(this, text, color);
    }
}
