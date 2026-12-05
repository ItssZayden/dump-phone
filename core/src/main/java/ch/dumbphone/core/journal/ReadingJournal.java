package ch.dumbphone.core.journal;

import ch.dumbphone.core.Days;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Turns KOReader's raw page reads into the journal's daily and per-book figures. */
public final class ReadingJournal {
    private static final int WEEK = 7;
    private static final long MIN_SECONDS = 60;
    private static final String GUIDE = "KOReader Quickstart";

    private ReadingJournal() {}

    public static JournalSummary summarize(List<Book> books, List<PageRead> reads, long nowEpochSeconds,
                                           int offsetSeconds) {
        long today = Days.localDay(nowEpochSeconds, offsetSeconds);
        Map<Long, Long> secondsPerDay = new HashMap<>();
        long total = 0;
        for (PageRead r : reads) {
            total += r.durationSeconds;
            long day = Days.localDay(r.startEpochSeconds, offsetSeconds);
            secondsPerDay.put(day, valueOr0(secondsPerDay.get(day)) + r.durationSeconds);
        }
        long[] week = new long[WEEK];
        long weekTotal = 0;
        for (int i = 0; i < WEEK; i++) {
            week[i] = valueOr0(secondsPerDay.get(today - (WEEK - 1) + i));
            weekTotal += week[i];
        }
        return new JournalSummary(week[WEEK - 1], weekTotal, total, week,
                bookStats(books, reads), secondsPerDay);
    }

    /** One line per book, though it was read in both readers; then those shown, the last read first. */
    private static List<BookStat> bookStats(List<Book> books, List<PageRead> reads) {
        Map<String, BookStat> same = new LinkedHashMap<>();
        for (Book book : books) {
            BookStat stat = statFor(book, reads);
            if (stat != null) same.put(key(book), merged(same.get(key(book)), stat));
        }
        List<BookStat> stats = new ArrayList<>();
        for (BookStat stat : same.values()) if (isShown(stat)) stats.add(stat);
        Collections.sort(stats, new Comparator<BookStat>() {
            @Override public int compare(BookStat a, BookStat b) {
                return Long.compare(b.lastRead, a.lastRead);
            }
        });
        return stats;
    }

    /** A book is the same in both readers when its title and authors are, capitals and spaces aside. */
    private static String key(Book book) {
        return (book.title.trim() + "\n" + book.authors.trim()).toLowerCase(Locale.ROOT);
    }

    /** The time of both, and how far the one read last says the book is. */
    private static BookStat merged(BookStat known, BookStat stat) {
        if (known == null) return stat;
        BookStat last = known.lastRead >= stat.lastRead ? known : stat;
        return new BookStat(last.book, known.seconds + stat.seconds, last.progress, last.lastRead);
    }

    /** KOReader's own guide and books barely opened (under a minute) are not listed. */
    private static boolean isShown(BookStat stat) {
        return stat.seconds >= MIN_SECONDS && !stat.book.title.startsWith(GUIDE);
    }

    private static BookStat statFor(Book book, List<PageRead> reads) {
        long seconds = 0, lastRead = Long.MIN_VALUE;
        Set<Integer> pages = new HashSet<>();
        for (PageRead r : reads) {
            if (r.bookId != book.id) continue;
            seconds += r.durationSeconds;
            pages.add(r.page);
            lastRead = Math.max(lastRead, r.startEpochSeconds);
        }
        if (pages.isEmpty()) return null;
        return new BookStat(book, seconds, progressOf(book, pages.size()), lastRead);
    }

    /** KOReader's books: share of pages read. SumiFlow's: the progress it logged. */
    private static double progressOf(Book book, int pagesRead) {
        if (book.knownProgress >= 0) return book.knownProgress;
        return book.pages > 0 ? Math.min(1.0, pagesRead / (double) book.pages) : 0.0;
    }

    private static long valueOr0(Long value) {
        return value == null ? 0 : value;
    }
}
