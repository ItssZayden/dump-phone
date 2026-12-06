package ch.dumbphone.learn;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.journal.ReadingGoal;
import ch.dumbphone.core.journal.WeekBars;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Levels;
import ch.dumbphone.core.learn.WeekGoal;
import ch.dumbphone.journal.JournalData;
import ch.dumbphone.ui.FlameView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.GoalDialog;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;

/**
 * The game's card, in Apprendre and in the statistics: the streak with its flame and the freezes in reserve; the
 * day's two goals, reading or cards, either of which keeps the streak; the days of the week reached against their
 * goal (a tap on a goal changes it); the level.
 */
final class GameCard {
    /** What the card shows, read off the main thread. */
    static final class State {
        final LearnProgress progress;
        final long today = LearnStore.today();
        final int cardGoal = LearnStore.goal();
        final int weekGoal = LearnStore.weekGoal();
        final int readGoal;

        State(Activity activity) {
            progress = LearnStore.game(activity);
            readGoal = JournalData.goalMinutes(activity);
        }
    }

    private final Activity activity;
    private final Runnable changed;

    private GameCard(Activity activity, Runnable changed) {
        this.activity = activity;
        this.changed = changed;
    }

    /** {@code changed} runs after a goal was changed, to show the card again. */
    static View make(Activity activity, State state, Runnable changed) {
        return new GameCard(activity, changed).card(state);
    }

    private View card(State state) {
        LinearLayout card = Ui.column(activity);
        card.setBackground(Ui.card(activity));
        int pad = Ui.dp(activity, 18);
        card.setPadding(pad, pad, pad, pad);
        card.addView(streakRow(state), Ui.matchWidth());
        card.addView(Ui.gap(activity, 18));
        long seconds = state.progress.minutes(state.today) * 60L;
        View reading = measure(ReadingGoal.label(seconds, state.readGoal), "Lecture : " + state.readGoal + " min par jour",
                ReadingGoal.fraction(seconds, state.readGoal));
        reading.setOnClickListener(v -> chooseReadingGoal());
        card.addView(reading, Ui.matchWidth());
        card.addView(Ui.gap(activity, 16));
        View cards = measure(state.progress.goalLabel(state.today, state.cardGoal), "ou cartes : " + state.cardGoal
                + " par jour", state.progress.goalShare(state.today, state.cardGoal));
        cards.setOnClickListener(v -> chooseCardGoal());
        card.addView(cards, Ui.matchWidth());
        card.addView(Ui.gap(activity, 16));
        View week = measure(WeekGoal.label(state.progress, state.today, state.weekGoal), state.weekGoal + " jours sur 7",
                WeekGoal.share(state.progress, state.today, state.weekGoal));
        week.setOnClickListener(v -> GoalDialog.show(activity, "Objectif de la semaine", WeekGoal.GOALS, " jours sur 7",
                this::saveWeekGoal));
        card.addView(week, Ui.matchWidth());
        card.addView(Ui.gap(activity, 16));
        int points = state.progress.points;
        card.addView(measure("Niveau " + Levels.level(points), Levels.toNext(points), Levels.share(points)), Ui.matchWidth());
        return card;
    }

    private View streakRow(State state) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        FlameView flame = new FlameView(activity);
        flame.setLit(state.progress.lit(state.today));
        row.addView(flame, new LinearLayout.LayoutParams(Ui.dp(activity, 30), Ui.dp(activity, 36)));
        TextView days = Ui.text(activity, WeekBars.counted(state.progress.streak(state.today), "Pas de série", "1 jour",
                " jours"), 26, Font.LIGHT, Palette.LABEL);
        days.setPadding(Ui.dp(activity, 12), 0, 0, 0);
        row.addView(days, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(Ui.text(activity, "Gels : " + state.progress.freezes, 13, Font.MEDIUM, Palette.SECONDARY));
        return row;
    }

    /** Two notes over a thin bar: what is measured on the left, what is left to do on the right. */
    private View measure(String left, String right, double share) {
        LinearLayout block = Ui.column(activity);
        block.setBackground(Ui.pressable(activity));
        LinearLayout notes = new LinearLayout(activity);
        notes.addView(Ui.text(activity, left, 15, Font.MEDIUM, Palette.LABEL), new LinearLayout.LayoutParams(0, -2, 1f));
        notes.addView(Ui.text(activity, right, 13, Font.REGULAR, Palette.SECONDARY));
        block.addView(notes, Ui.matchWidth());
        block.addView(Ui.gap(activity, 8));
        ProgressLine line = new ProgressLine(activity);
        line.setProgress(share);
        block.addView(line, Ui.matchWidth());
        return block;
    }

    private void chooseReadingGoal() {
        GoalDialog.show(activity, "Objectif de lecture", ReadingGoal.CHOICES, " minutes par jour", this::saveReadingGoal);
    }

    /** The day is reached at once when its reading makes the new goal: the next game brought up to date says so. */
    private void saveReadingGoal(int minutes) {
        JournalData.saveGoal(minutes);
        changed.run();
    }

    private void chooseCardGoal() {
        GoalDialog.show(activity, "Objectif de cartes", LearnStore.GOALS, " cartes par jour", this::saveCardGoal);
    }

    private void saveWeekGoal(int days) {
        LearnStore.saveWeekGoal(days);
        changed.run();
    }

    private void saveCardGoal(int cards) {
        LearnStore.saveGoal(cards);
        LearnStore.saveProgress(LearnStore.progress().goalChanged(LearnStore.today(), cards));
        changed.run();
    }
}
