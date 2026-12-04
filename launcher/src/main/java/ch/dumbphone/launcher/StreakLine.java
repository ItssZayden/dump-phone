package ch.dumbphone.launcher;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.journal.HomeStats;
import ch.dumbphone.journal.JournalData;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.FlameView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;

/**
 * The home screen's line about reading: the streak with its flame, today's minutes against the daily goal,
 * and a thin bar that fills with the goal. A tap opens Onde, where the journal is.
 */
final class StreakLine extends LinearLayout {
    private final Activity activity;
    private final FlameView flame;
    private final TextView streak;
    private final TextView today;
    private final ProgressLine goal;

    StreakLine(Activity activity, final Runnable open) {
        super(activity);
        this.activity = activity;
        setOrientation(VERTICAL);
        setBackground(Ui.pressable(activity));
        setPadding(0, Ui.dp(activity, 8), 0, Ui.dp(activity, 10));
        flame = new FlameView(activity);
        streak = Ui.text(activity, "", 17, Font.MEDIUM, Palette.LABEL);
        today = Ui.text(activity, "", 13, Font.MEDIUM, Palette.SECONDARY);
        goal = new ProgressLine(activity);
        addView(row(), Ui.matchWidth());
        addView(Ui.gap(activity, 10));
        addView(goal, Ui.matchWidth());
        setOnClickListener(v -> open.run());
    }

    private View row() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(flame, new LayoutParams(Ui.dp(activity, 20), Ui.dp(activity, 24)));
        streak.setPadding(Ui.dp(activity, 10), 0, 0, 0);
        row.addView(streak, new LayoutParams(0, -2, 1f));
        row.addView(today);
        return row;
    }

    /** Reads the journal off the main thread; the line keeps what it showed until the answer comes. */
    void refresh() {
        Async.load(() -> HomeStats.of(JournalData.summary(activity), JournalData.goalMinutes(activity)), this::show);
    }

    private void show(HomeStats stats) {
        flame.setLit(stats.lit);
        streak.setText(stats.streak);
        streak.setTextColor(stats.lit ? Palette.LABEL : Palette.SECONDARY);
        today.setText(stats.today);
        goal.setProgress(stats.goal);
    }
}
