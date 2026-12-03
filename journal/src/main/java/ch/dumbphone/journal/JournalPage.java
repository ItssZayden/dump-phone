package ch.dumbphone.journal;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.Durations;
import ch.dumbphone.core.journal.Book;
import ch.dumbphone.core.journal.BookStat;
import ch.dumbphone.core.journal.PageRead;
import ch.dumbphone.core.reader.ReadingLog;
import ch.dumbphone.core.journal.JournalSummary;
import ch.dumbphone.core.journal.ReadingGoal;
import ch.dumbphone.core.journal.ReadingJournal;
import ch.dumbphone.core.journal.WeekBars;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Streams;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.RingView;
import ch.dumbphone.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** The reading journal from KOReader's statistics: today, the last week, and each book. Onde's "Lecture" tab. */
public final class JournalPage {
    private static final String[] WEEKDAY_LETTERS = {"D", "L", "M", "M", "J", "V", "S"};

    private final Context context;
    private final LinearLayout page;

    public JournalPage(Context context, LinearLayout page) {
        this.context = context;
        this.page = page;
    }

    /** Reads the statistics off the main thread, then fills the page. */
    public void show() {
        Async.load(this::summarize, this::render);
    }

    /** KOReader's statistics and SumiFlow's reading log together; null before any reading. */
    private JournalSummary summarize() {
        KoreaderStats koreader = KoreaderStats.loadOrEmpty(context);
        ReadingLog.Parsed sumiflow = ReadingLog.parse(Streams.text(SumiflowLog.file()));
        List<Book> books = new ArrayList<>(koreader.books);
        books.addAll(sumiflow.books);
        List<PageRead> reads = new ArrayList<>(koreader.reads);
        reads.addAll(sumiflow.reads);
        return reads.isEmpty() ? null : summarize(books, reads);
    }

    private static JournalSummary summarize(List<Book> books, List<PageRead> reads) {
        long now = System.currentTimeMillis();
        return ReadingJournal.summarize(books, reads, now / 1000, TimeZone.getDefault().getOffset(now) / 1000);
    }

    private void render(JournalSummary s) {
        page.removeAllViews();
        if (s == null) {
            page.addView(Ui.text(context, "Lisez un livre dans SumiFlow : votre journal apparaîtra ici.", 17,
                    Font.REGULAR, Palette.SECONDARY));
        } else {
            renderSummary(s);
        }
    }

    private void renderSummary(JournalSummary s) {
        page.addView(todayCard(s), Ui.matchWidth());
        page.addView(Ui.gap(context, 12));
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

    /** Today's time and streak on the left; the daily goal's ring on the right, tap it to change the goal. */
    private View todayCard(JournalSummary s) {
        LinearLayout card = card();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = Ui.column(context);
        left.addView(Ui.caption(context, "Aujourd'hui"));
        TextView value = Ui.text(context, Durations.human(s.todaySeconds), 44, Font.LIGHT, Palette.LABEL);
        value.setPadding(0, Ui.dp(context, 10), 0, Ui.dp(context, 10));
        left.addView(value);
        left.addView(streakLine(s.streakDays));
        card.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(goal(s.todaySeconds));
        return card;
    }

    private View goal(long todaySeconds) {
        int minutes = goalMinutes();
        LinearLayout goal = Ui.column(context);
        goal.setGravity(Gravity.CENTER_HORIZONTAL);
        RingView ring = new RingView(context);
        ring.setProgress(ReadingGoal.fraction(todaySeconds, minutes));
        int size = Ui.dp(context, 72);
        goal.addView(ring, new LinearLayout.LayoutParams(size, size));
        goal.addView(Ui.gap(context, 8));
        TextView label = Ui.text(context, ReadingGoal.label(todaySeconds, minutes), 12, Font.MEDIUM, Palette.SECONDARY);
        label.setSingleLine(true);
        goal.addView(label, new LinearLayout.LayoutParams(-2, -2));
        goal.setOnClickListener(v -> chooseGoal());
        return goal;
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences("journal", Context.MODE_PRIVATE);
    }

    private int goalMinutes() {
        return ReadingGoal.decode(prefs().getString("goal", null));
    }

    private void chooseGoal() {
        String[] labels = new String[ReadingGoal.CHOICES.length];
        for (int i = 0; i < labels.length; i++) labels[i] = ReadingGoal.CHOICES[i] + " minutes par jour";
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setTitle("Objectif de lecture")
                .setItems(labels, (d, which) -> saveGoal(ReadingGoal.CHOICES[which]))
                .show();
    }

    private void saveGoal(int minutes) {
        prefs().edit().putString("goal", String.valueOf(minutes)).apply();
        show();
    }

    private TextView streakLine(int days) {
        String text = WeekBars.streakText(days);
        if (text == null) {
            return Ui.text(context, "Lisez aujourd'hui pour lancer une série", 15, Font.REGULAR, Palette.SECONDARY);
        }
        return Ui.text(context, "●  " + text, 15, Font.MEDIUM, Palette.ACCENT);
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
