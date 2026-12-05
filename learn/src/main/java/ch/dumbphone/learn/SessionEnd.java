package ch.dumbphone.learn;

import android.app.Activity;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.journal.WeekBars;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.ui.FlameView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/** What a review or a lesson ends on: the flame, the streak, the points just earned and the day's goal. */
final class SessionEnd {
    private SessionEnd() {}

    /** Fills {@code page} with the end screen; its button closes the activity. */
    static void show(final Activity activity, LinearLayout page, LearnProgress progress, int pointsAtStart) {
        long today = LearnStore.today();
        page.removeAllViews();
        LinearLayout middle = Ui.column(activity);
        middle.setGravity(Gravity.CENTER);
        FlameView flame = new FlameView(activity);
        flame.setLit(progress.lit(today));
        middle.addView(flame, new LinearLayout.LayoutParams(Ui.dp(activity, 60), Ui.dp(activity, 72)));
        middle.addView(centred(activity, WeekBars.counted(progress.streak(today), "Pas encore de série", "1 jour", " jours"),
                28, Font.LIGHT, Palette.LABEL), Ui.matchWidth());
        middle.addView(centred(activity, "+" + (progress.points - pointsAtStart) + " points  ·  "
                + progress.goalLabel(today, LearnStore.goal()), 15, Font.MEDIUM, Palette.SECONDARY), Ui.matchWidth());
        page.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(Ui.actionButton(activity, "Terminer", v -> activity.finish()), Ui.matchWidth());
    }

    static TextView centred(Activity activity, String text, float size, Font font, int color) {
        TextView view = Ui.text(activity, text, size, font, color);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, Ui.dp(activity, 16), 0, Ui.dp(activity, 16));
        return view;
    }
}
