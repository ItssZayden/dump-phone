package ch.dumbphone.learn;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.journal.HomeStats;
import ch.dumbphone.core.journal.ReadingGoal;
import ch.dumbphone.core.journal.WeekBars;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Levels;
import ch.dumbphone.core.learn.WeekGoal;
import ch.dumbphone.core.theme.Tint;
import ch.dumbphone.journal.JournalData;
import ch.dumbphone.ui.FlameView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.GoalDialog;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;

/**
 * The game's card, in Apprendre and in the statistics: the streak with its flame, the level and the freezes in
 * reserve, the bar to the next level; then the day's two goals, cards or reading, either of which keeps the streak,
 * and the days of the week reached against their goal. A tap on a goal changes it.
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

    /** A dark card: the streak and the level, the bar to the next level, then one chip per goal. */
    private View card(State state) {
        LinearLayout card = Ui.column(activity);
        card.setBackground(Ui.inverseCard(activity));
        card.setPadding(Ui.dp(activity, 16), Ui.dp(activity, 14), Ui.dp(activity, 16), Ui.dp(activity, 14));
        card.addView(streakRow(state), Ui.matchWidth());
        card.addView(Ui.gap(activity, 10));
        ProgressLine level = new ProgressLine(activity);
        level.setColors(Tint.mix(Palette.LABEL, Palette.BACKGROUND, 0.2), light());
        level.setCut(Palette.LABEL);
        level.setProgress(Levels.share(state.progress.points));
        card.addView(level, Ui.matchWidth());
        card.addView(Ui.gap(activity, 10));
        HomeStats today = HomeStats.of(state.progress, state.today, state.cardGoal, state.readGoal);
        card.addView(Ui.row(activity, goal(today.cards, this::chooseCardGoal), goal(today.reading, this::chooseReadingGoal),
                goal(WeekGoal.chip(state.progress, state.today, state.weekGoal), this::chooseWeekGoal)), Ui.matchWidth());
        return card;
    }

    /** The accent made lighter, to read on the dark card. */
    private static int light() {
        return Tint.mix(Palette.ACCENT, Palette.BACKGROUND, 0.45);
    }

    private View streakRow(State state) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        FlameView flame = new FlameView(activity);
        flame.setLit(state.progress.lit(state.today));
        row.addView(flame, new LinearLayout.LayoutParams(Ui.dp(activity, 26), Ui.dp(activity, 30)));
        LinearLayout words = Ui.column(activity);
        words.setPadding(Ui.dp(activity, 12), 0, Ui.dp(activity, 8), 0);
        words.addView(Ui.text(activity, WeekBars.counted(state.progress.streak(state.today), "Pas de série", "1 jour de suite",
                " jours de suite"), 18, Font.BOLD, Palette.BACKGROUND));
        words.addView(Ui.gap(activity, 3));
        words.addView(Ui.text(activity, Levels.title(state.progress.points, state.progress.freezes), 12, Font.REGULAR,
                Palette.INVERSE_SECONDARY));
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(Ui.text(activity, Levels.points(state.progress.points), 12, Font.MEDIUM, light()));
        return row;
    }

    /** A goal in short, on a darker chip; a tap changes it. */
    private View goal(String text, Runnable change) {
        TextView chip = Ui.text(activity, text.replace(" min", ""), 11, Font.MEDIUM, Palette.BACKGROUND);
        chip.setGravity(Gravity.CENTER);
        chip.setSingleLine(true);
        chip.setPadding(0, Ui.dp(activity, 7), 0, Ui.dp(activity, 7));
        chip.setBackground(Ui.rounded(Tint.mix(Palette.LABEL, Palette.BACKGROUND, 0.1), Ui.dp(activity, 10)));
        chip.setOnClickListener(v -> change.run());
        return chip;
    }

    private void chooseWeekGoal() {
        GoalDialog.show(activity, "Objectif de la semaine", WeekGoal.GOALS, " jours sur 7", this::saveWeekGoal);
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
