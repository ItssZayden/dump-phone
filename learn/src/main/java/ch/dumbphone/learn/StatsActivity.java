package ch.dumbphone.learn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;
import ch.dumbphone.core.journal.JournalSummary;
import ch.dumbphone.core.learn.Records;
import ch.dumbphone.journal.JournalData;
import ch.dumbphone.journal.ReadingSections;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.util.List;

/**
 * All the statistics in one place, opened from home's streak line: the game (streak, the day's goals, the level),
 * the records, the reading of the last week and each book, and how far each language course is. At the end, the
 * days can be exported as a table (CSV).
 */
public class StatsActivity extends ThemedActivity {
    /** What the screen shows, read off the main thread. */
    private static final class Stats {
        final GameCard.State game;
        final JournalSummary journal;
        final List<String> records;
        final Courses courses = new Courses();

        Stats(Activity activity) {
            game = new GameCard.State(activity);
            journal = JournalData.summary(activity);
            records = Records.of(game.progress, journal == null ? 0 : journal.totalSeconds);
        }
    }

    private LinearLayout content;

    public static void open(Context context) {
        context.startActivity(new Intent(context, StatsActivity.class));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(Ui.largeTitle(this, "Statistiques"));
        content = Ui.column(this);
        page.addView(content, Ui.matchWidth());
    }

    @Override protected void onShow() {
        Async.load(() -> new Stats(this), this::show);
    }

    private void show(Stats stats) {
        content.removeAllViews();
        content.addView(GameCard.make(this, stats.game, this::onShow), Ui.matchWidth());
        content.addView(Ui.gap(this, 12));
        content.addView(records(stats.records), Ui.matchWidth());
        content.addView(Ui.gap(this, 12));
        ReadingSections.add(this, content, stats.journal);
        content.addView(Ui.gap(this, 18));
        content.addView(Ui.caption(this, "Langues"));
        content.addView(Ui.gap(this, 8));
        for (int i = 0; i < stats.courses.files.size(); i++) {
            content.addView(stats.courses.card(this, i), Ui.matchWidth());
            content.addView(Ui.gap(this, 10));
        }
        content.addView(Ui.gap(this, 8));
        content.addView(Ui.actionButton(this, "Exporter en tableau (CSV)", v -> export(stats)), Ui.matchWidth());
    }

    /** Each day's cards, reading, goal and freeze, in a file to open in a spreadsheet. */
    private void export(Stats stats) {
        String path = LearnStore.exportStats(stats.game.progress);
        Toast.makeText(this, "Enregistré : " + path, Toast.LENGTH_LONG).show();
    }

    /** One line per record: its name on the left, its value on the right. */
    private LinearLayout records(List<String> records) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        int pad = Ui.dp(this, 18);
        card.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 8));
        for (int i = 0; i < records.size(); i += 2) card.addView(record(records.get(i), records.get(i + 1)), Ui.matchWidth());
        return card;
    }

    private LinearLayout record(String name, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        row.addView(Ui.text(this, name, 15, Font.REGULAR, Palette.SECONDARY), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(Ui.text(this, value, 15, Font.MEDIUM, Palette.LABEL));
        return row;
    }
}
