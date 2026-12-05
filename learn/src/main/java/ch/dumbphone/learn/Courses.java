package ch.dumbphone.learn;

import android.app.Activity;
import android.widget.LinearLayout;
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

    /** Course {@code i} as a card: its name, its next lesson and how far it is. */
    LinearLayout card(Activity activity, int i) {
        LinearLayout card = Screen.card(activity, LearnStore.name(files.get(i)), lessons.get(i));
        card.addView(Ui.gap(activity, 12));
        ProgressLine line = new ProgressLine(activity);
        line.setProgress(shares.get(i));
        card.addView(line, Ui.matchWidth());
        return card;
    }
}
