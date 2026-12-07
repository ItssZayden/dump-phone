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
 * The home screen's card about the game: the streak with its flame, the week against its goal and the cards to
 * review, then today's reading and cards, each with its own bar. A tap opens the statistics.
 */
final class StreakLine extends LinearLayout {
    private final Activity activity;
    private final FlameView flame;
    private final TextView streak;
    private final TextView more;
    private final TextView reading;
    private final TextView cards;
    private final ProgressLine readBar;
    private final ProgressLine cardBar;

    StreakLine(Activity activity, final Runnable open) {
        super(activity);
        this.activity = activity;
        setGravity(Gravity.CENTER_VERTICAL);
        setBackground(Ui.card(activity));
        setPadding(Ui.dp(activity, 16), Ui.dp(activity, 14), Ui.dp(activity, 16), Ui.dp(activity, 14));
        flame = new FlameView(activity);
        addView(flame, new LayoutParams(Ui.dp(activity, 26), Ui.dp(activity, 30)));
        streak = Ui.text(activity, "", 16, Font.BOLD, Palette.LABEL);
        more = Ui.text(activity, "", 12, Font.REGULAR, Palette.SECONDARY);
        reading = Ui.text(activity, "", 12, Font.REGULAR, Palette.SECONDARY);
        cards = Ui.text(activity, "", 12, Font.REGULAR, Palette.SECONDARY);
        readBar = bar();
        cardBar = bar();
        LinearLayout body = Ui.column(activity);
        body.setPadding(Ui.dp(activity, 14), 0, 0, 0);
        body.addView(streak);
        body.addView(Ui.gap(activity, 3));
        body.addView(more);
        body.addView(Ui.gap(activity, 8));
        body.addView(Ui.row(activity, goal(reading, readBar), goal(cards, cardBar)), Ui.matchWidth());
        addView(body, new LayoutParams(0, -2, 1f));
        setOnClickListener(v -> open.run());
    }

    private ProgressLine bar() {
        ProgressLine bar = new ProgressLine(activity);
        bar.setCut(Palette.CARD);
        return bar;
    }

    /** One goal: its line over its bar. */
    private View goal(TextView line, ProgressLine bar) {
        LinearLayout goal = Ui.column(activity);
        goal.addView(line);
        goal.addView(Ui.gap(activity, 4));
        goal.addView(bar, Ui.matchWidth());
        return goal;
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
        reading.setText(stats.reading);
        readBar.setProgress(stats.readShare);
        cards.setText(stats.cards);
        cardBar.setProgress(stats.cardShare);
    }
}
