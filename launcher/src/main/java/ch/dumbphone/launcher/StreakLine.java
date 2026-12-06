package ch.dumbphone.launcher;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.journal.HomeStats;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.journal.JournalData;
import ch.dumbphone.learn.LearnStore;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.FlameView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;

/**
 * The home screen's line about the game: the streak with its flame, today's reading and cards against their daily
 * goals, the week against its goal and the cards to review, and a thin bar that fills with the nearest goal. A tap opens the statistics.
 */
final class StreakLine extends LinearLayout {
    private final Activity activity;
    private final FlameView flame;
    private final TextView streak;
    private final TextView today;
    private final TextView more;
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
        more = Ui.text(activity, "", 13, Font.MEDIUM, Palette.SECONDARY);
        more.setPadding(Ui.dp(activity, 30), Ui.dp(activity, 4), 0, 0);
        goal = new ProgressLine(activity);
        addView(row(), Ui.matchWidth());
        addView(more, Ui.matchWidth());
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

    /** Brings the game up to date off the main thread; the line keeps what it showed until the answer comes. */
    void refresh() {
        Async.load(this::read, this::show);
    }

    /** Off the main thread: the journal and every deck are read. */
    private Object[] read() {
        LearnProgress game = LearnStore.game(activity);
        long day = LearnStore.today();
        return new Object[] {HomeStats.of(game, day, LearnStore.goal(), JournalData.goalMinutes(activity)),
                HomeStats.more(game, day, LearnStore.weekGoal(), LearnStore.due())};
    }

    private void show(Object[] read) {
        show((HomeStats) read[0]);
        more.setText((String) read[1]);
    }

    private void show(HomeStats stats) {
        flame.setLit(stats.lit);
        streak.setText(stats.streak);
        streak.setTextColor(stats.lit ? Palette.LABEL : Palette.SECONDARY);
        today.setText(stats.today);
        goal.setProgress(stats.goal);
    }
}
