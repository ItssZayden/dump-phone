package ch.dumbphone.journal;

import android.content.Context;
import android.os.Environment;
import ch.dumbphone.core.Days;
import ch.dumbphone.core.journal.Book;
import ch.dumbphone.core.journal.JournalSummary;
import ch.dumbphone.core.journal.PageRead;
import ch.dumbphone.core.journal.ReadingGoal;
import ch.dumbphone.core.journal.ReadingJournal;
import ch.dumbphone.core.reader.ReadingLog;
import ch.dumbphone.ui.Streams;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * What the journal is made from, for Onde's journal page and for the home screen's reading line: KOReader's
 * statistics and SumiFlow's reading log, and the daily goal. The goal lives on the SD card so both apps see it.
 */
public final class JournalData {
    /** What the last summary was made from: the two files' dates and the day. */
    private static String summarizedFrom;
    private static JournalSummary summary;

    private JournalData() {}

    /** Null before any reading. Read again only when a file changed or the day turned. */
    public static synchronized JournalSummary summary(Context context) {
        long now = System.currentTimeMillis();
        int offset = TimeZone.getDefault().getOffset(now) / 1000;
        String from = KoreaderStats.source().lastModified() + ":" + SumiflowLog.file().lastModified() + ":"
                + Days.localDay(now / 1000, offset);
        if (!from.equals(summarizedFrom)) summary = read(context, now / 1000, offset);
        summarizedFrom = from;
        return summary;
    }

    private static JournalSummary read(Context context, long nowSeconds, int offsetSeconds) {
        KoreaderStats koreader = KoreaderStats.loadOrEmpty(context);
        ReadingLog.Parsed sumiflow = ReadingLog.parse(Streams.text(SumiflowLog.file()));
        List<Book> books = new ArrayList<>(koreader.books);
        books.addAll(sumiflow.books);
        List<PageRead> reads = new ArrayList<>(koreader.reads);
        reads.addAll(sumiflow.reads);
        return reads.isEmpty() ? null : ReadingJournal.summarize(books, reads, nowSeconds, offsetSeconds);
    }

    private static File goalFile() {
        return new File(Environment.getExternalStorageDirectory(), ".dumbphone/objectif");
    }

    /** Minutes of reading a day. A goal chosen before the file existed is moved to it. */
    public static int goalMinutes(Context context) {
        String kept = Streams.text(goalFile()).trim();
        return ReadingGoal.decode(kept.isEmpty() ? moved(context) : kept);
    }

    private static String moved(Context context) {
        String old = context.getSharedPreferences("journal", Context.MODE_PRIVATE).getString("goal", null);
        if (old != null) write(old);
        return old;
    }

    public static void saveGoal(int minutes) {
        write(String.valueOf(minutes));
    }

    /** A full or missing card only loses the choice: the goal falls back to its usual value. */
    private static void write(String minutes) {
        goalFile().getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(goalFile())) {
            out.write(minutes.getBytes("UTF-8"));
        } catch (IOException ignored) {
            // the usual goal is used
        }
    }
}
