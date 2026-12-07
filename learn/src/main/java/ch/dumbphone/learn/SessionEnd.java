package ch.dumbphone.learn;

import android.app.Activity;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.journal.HomeStats;
import ch.dumbphone.core.journal.WeekBars;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Levels;
import ch.dumbphone.ui.FlameView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;

/** What a review or a lesson ends on: the flame, the streak, the points just earned, the day's cards, the level. */
final class SessionEnd {
    private SessionEnd() {}

    /** Fills {@code page} with the end screen: a big flame, the streak, three tiles; its button closes the activity. */
    static void show(final Activity activity, LinearLayout page, LearnProgress progress, int pointsAtStart) {
        long today = LearnStore.today();
        page.removeAllViews();
        LinearLayout middle = Ui.column(activity);
        middle.setGravity(Gravity.CENTER);
        FlameView flame = new FlameView(activity);
        flame.setLit(progress.lit(today));
        middle.addView(flame, new LinearLayout.LayoutParams(Ui.dp(activity, 80), Ui.dp(activity, 96)));
        middle.addView(centred(activity, WeekBars.counted(progress.streak(today), "Pas encore de série", "1 jour de suite !",
                " jours de suite !"), 26, Font.BOLD, Palette.LABEL), Ui.matchWidth());
        HomeStats day = HomeStats.of(progress, today, LearnStore.goal(), 1);
        middle.addView(Ui.row(activity, Ui.tile(activity, "+" + (progress.points - pointsAtStart), "points"),
                Ui.tile(activity, day.cards.replace("Cartes ", ""), "cartes du jour"),
                Ui.tile(activity, String.valueOf(Levels.level(progress.points)), "niveau")), Ui.matchWidth());
        middle.addView(Ui.gap(activity, 16));
        ProgressLine level = new ProgressLine(activity);
        level.setProgress(Levels.share(progress.points));
        middle.addView(level, Ui.matchWidth());
        middle.addView(centred(activity, Levels.toNext(progress.points), 12, Font.REGULAR, Palette.SECONDARY), Ui.matchWidth());
        page.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(Ui.primaryButton(activity, "Terminer", v -> activity.finish()), Ui.matchWidth());
    }

    static TextView centred(Activity activity, String text, float size, Font font, int color) {
        TextView view = Ui.text(activity, text, size, font, color);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, Ui.dp(activity, 16), 0, Ui.dp(activity, 16));
        return view;
    }
}
