package ch.dumbphone.core.reader;

import ch.dumbphone.core.journal.Book;
import ch.dumbphone.core.journal.PageRead;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SumiFlow's reading time, one line per stretch on a page, appended to a text file that Onde's journal
 * reads next to KOReader's statistics. "book" lines name a book; "read" lines say when, how long, and
 * how far into the book.
 */
public final class ReadingLog {
    /** SumiFlow's books get ids far from KOReader's, so the journal can hold both. */
    public static final long FIRST_ID = 1_000_000_000L;
    /** On the SD card. */
    public static final String FILE = ".dumbphone/lecture.log";
    private static final String TAB = "\t";

    private ReadingLog() {}

    public static String bookLine(String key, String title, String authors) {
        return "book" + TAB + clean(key) + TAB + clean(title) + TAB + clean(authors) + "\n";
    }

    public static String readLine(String key, long startEpochSeconds, int seconds, double progress) {
        return "read" + TAB + clean(key) + TAB + startEpochSeconds + TAB + seconds + TAB + progress + "\n";
    }

    private static String clean(String text) {
        return text.replaceAll("[\\t\\r\\n]+", " ");
    }

    /** What the journal needs. */
    public static final class Parsed {
        public final List<Book> books = new ArrayList<>();
        public final List<PageRead> reads = new ArrayList<>();
    }

    public static Parsed parse(String log) {
        Map<String, String[]> named = new LinkedHashMap<>();
        Map<String, Double> progress = new LinkedHashMap<>();
        List<String[]> reads = new ArrayList<>();
        for (String line : (log == null ? "" : log).split("\n")) sort(line.split(TAB), named, reads);
        return build(named, progress, reads);
    }

    private static void sort(String[] f, Map<String, String[]> named, List<String[]> reads) {
        if (f.length == 4 && f[0].equals("book")) named.put(f[1], f);
        if (f.length == 5 && f[0].equals("read")) reads.add(f);
    }

    private static Parsed build(Map<String, String[]> named, Map<String, Double> progress, List<String[]> reads) {
        Map<String, Long> ids = new LinkedHashMap<>();
        for (String key : named.keySet()) ids.put(key, FIRST_ID + ids.size());
        Parsed parsed = new Parsed();
        for (String[] r : reads) addRead(parsed, ids.get(r[1]), r, progress);
        for (String[] b : named.values()) parsed.books.add(new Book(ids.get(b[1]), b[2], b[3], 0, progressOf(progress, b[1])));
        return parsed;
    }

    private static void addRead(Parsed parsed, Long id, String[] r, Map<String, Double> progress) {
        if (id == null) return;
        progress.put(r[1], Double.parseDouble(r[4]));
        parsed.reads.add(new PageRead(id, (int) (Double.parseDouble(r[4]) * 1000), Long.parseLong(r[2]),
                Integer.parseInt(r[3])));
    }

    private static double progressOf(Map<String, Double> progress, String key) {
        Double p = progress.get(key);
        return p == null ? 0 : p;
    }
}
