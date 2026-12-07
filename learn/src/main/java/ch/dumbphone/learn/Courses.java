package ch.dumbphone.learn;

import android.app.Activity;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.learn.Lesson;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** The language courses with how far each is, read off the main thread; shown in Apprendre and the statistics. */
final class Courses {
    final List<File> files = LearnStore.courses();
    /** Under each course: the lesson it is at, or that it is finished; and how far it is, from 0 to 1. */
    final List<String> lessons = new ArrayList<>();
    final List<Double> shares = new ArrayList<>();

    Courses() {
        for (File course : files) add(Lesson.count(LearnStore.cards(course)), LearnStore.lessonsDone(course));
    }

    private void add(int count, int done) {
        lessons.add(Lesson.status(done, count));
        shares.add(Lesson.share(done, count));
    }

    /** Course {@code i} as a small tile: its name, its next lesson and how far it is. */
    LinearLayout tile(Activity activity, int i) {
        LinearLayout tile = Ui.column(activity);
        tile.setBackground(Ui.card(activity));
        tile.setPadding(Ui.dp(activity, 12), Ui.dp(activity, 10), Ui.dp(activity, 12), Ui.dp(activity, 12));
        TextView name = Ui.text(activity, LearnStore.name(files.get(i)), 15, Font.BOLD, Palette.LABEL);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        tile.addView(name);
        tile.addView(Ui.gap(activity, 4));
        tile.addView(Ui.text(activity, lessons.get(i), 11, Font.REGULAR, Palette.SECONDARY));
        tile.addView(Ui.gap(activity, 8));
        ProgressLine line = new ProgressLine(activity);
        line.setCut(Palette.CARD);
        line.setProgress(shares.get(i));
        tile.addView(line, Ui.matchWidth());
        return tile;
    }
}
