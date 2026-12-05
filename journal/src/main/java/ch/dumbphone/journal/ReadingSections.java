package ch.dumbphone.journal;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.Durations;
import ch.dumbphone.core.journal.BookStat;
import ch.dumbphone.core.journal.JournalSummary;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;
import java.util.Calendar;
import java.util.Locale;

/**
 * The reading parts of the statistics, from KOReader's statistics and SumiFlow's log: the time read on each of the
 * last seven days, then each book with how far it is and the time spent on it.
 */
public final class ReadingSections {
    private static final String[] WEEKDAY_LETTERS = {"D", "L", "M", "M", "J", "V", "S"};

    private final Context context;
    private final LinearLayout page;

    private ReadingSections(Context context, LinearLayout page) {
        this.context = context;
        this.page = page;
    }

    /** Adds the sections to {@code page}; {@code summary} is null before any reading. */
    public static void add(Context context, LinearLayout page, JournalSummary summary) {
        new ReadingSections(context, page).add(summary);
    }

    private void add(JournalSummary s) {
        if (s == null) {
            page.addView(Ui.text(context, "Lisez un livre : votre lecture apparaîtra ici.", 15, Font.REGULAR,
                    Palette.SECONDARY));
            return;
        }
        page.addView(weekCard(s), Ui.matchWidth());
        page.addView(Ui.gap(context, 28));
        page.addView(Ui.caption(context, "Livres"));
        page.addView(Ui.gap(context, 8));
        for (BookStat book : s.books) {
            page.addView(bookCard(book), Ui.matchWidth());
            page.addView(Ui.gap(context, 10));
        }
    }

    private LinearLayout card() {
        LinearLayout card = Ui.column(context);
        card.setBackground(Ui.card(context));
        int pad = Ui.dp(context, 18);
        card.setPadding(pad, pad, pad, pad);
        return card;
    }

    private View weekCard(JournalSummary s) {
        LinearLayout card = card();
        LinearLayout header = new LinearLayout(context);
        header.addView(Ui.caption(context, "7 derniers jours"), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView total = Ui.text(context, Durations.human(s.weekSeconds), 13, Font.MEDIUM, Palette.SECONDARY);
        total.setGravity(Gravity.END);
        header.addView(total);
        card.addView(header, Ui.matchWidth());
        card.addView(Ui.gap(context, 16));
        WeekChart chart = new WeekChart(context);
        chart.show(s.lastSevenDays, lastSevenDayLetters());
        card.addView(chart, Ui.matchWidth());
        return card;
    }

    private static String[] lastSevenDayLetters() {
        String[] letters = new String[7];
        Calendar day = Calendar.getInstance();
        day.add(Calendar.DAY_OF_YEAR, -6);
        for (int i = 0; i < 7; i++) {
            letters[i] = WEEKDAY_LETTERS[day.get(Calendar.DAY_OF_WEEK) - 1];
            day.add(Calendar.DAY_OF_YEAR, 1);
        }
        return letters;
    }

    private View bookCard(BookStat stat) {
        LinearLayout card = card();
        card.addView(Ui.text(context, stat.book.title, 17, Font.MEDIUM, Palette.LABEL));
        card.addView(Ui.gap(context, 4));
        card.addView(Ui.text(context, stat.book.authors, 13, Font.REGULAR, Palette.SECONDARY));
        card.addView(Ui.gap(context, 14));
        ProgressLine line = new ProgressLine(context);
        line.setProgress(stat.progress);
        card.addView(line, Ui.matchWidth());
        card.addView(Ui.gap(context, 8));
        LinearLayout footer = new LinearLayout(context);
        String percent = String.format(Locale.FRENCH, "%d %%", Math.round(stat.progress * 100));
        footer.addView(Ui.text(context, percent, 13, Font.MEDIUM, Palette.SECONDARY),
                new LinearLayout.LayoutParams(0, -2, 1f));
        footer.addView(Ui.text(context, Durations.human(stat.seconds), 13, Font.MEDIUM, Palette.SECONDARY));
        card.addView(footer, Ui.matchWidth());
        return card;
    }
}
