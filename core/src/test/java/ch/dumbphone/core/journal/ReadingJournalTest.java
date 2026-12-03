package ch.dumbphone.core.journal;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class ReadingJournalTest {
    private static final long DAY = 86_400;
    private static final long NOON_DAY_10 = 10 * DAY + 12 * 3600;
    private static final Book WALDEN = new Book(1, "Walden", "Thoreau", 100);
    private static final Book CANDIDE = new Book(2, "Candide", "Voltaire", 50);
    private static final List<Book> BOOKS = Arrays.asList(WALDEN, CANDIDE);

    private static PageRead read(Book book, int page, long start, int seconds) {
        return new PageRead(book.id, page, start, seconds);
    }

    private static JournalSummary summarize(PageRead... reads) {
        return ReadingJournal.summarize(BOOKS, Arrays.asList(reads), NOON_DAY_10, 0);
    }

    @Test public void todayAddsUpOnlyTodaysReading() {
        JournalSummary s = summarize(
                read(WALDEN, 1, NOON_DAY_10 - 60, 30),
                read(WALDEN, 2, NOON_DAY_10 - 30, 30),
                read(WALDEN, 3, NOON_DAY_10 - DAY, 600));
        assertEquals(60, s.todaySeconds);
    }

    @Test public void lastSevenDaysOldestFirstEndingToday() {
        JournalSummary s = summarize(
                read(WALDEN, 1, NOON_DAY_10, 70),
                read(WALDEN, 2, NOON_DAY_10 - 6 * DAY, 20),
                read(WALDEN, 3, NOON_DAY_10 - 7 * DAY, 999));
        assertArrayEquals(new long[] {20, 0, 0, 0, 0, 0, 70}, s.lastSevenDays);
        assertEquals(90, s.weekSeconds);
    }

    @Test public void offsetDecidesWhichDayAReadBelongsTo() {
        long lateEveningUtc = 11 * DAY - 1800; // 00:30 on day 11 in CET
        JournalSummary s = ReadingJournal.summarize(BOOKS,
                Arrays.asList(read(WALDEN, 1, lateEveningUtc, 40)), 11 * DAY + 3600, 3600);
        assertEquals(40, s.todaySeconds);
    }

    @Test public void streakCountsConsecutiveDaysEndingToday() {
        JournalSummary s = summarize(
                read(WALDEN, 1, NOON_DAY_10, 10),
                read(WALDEN, 2, NOON_DAY_10 - DAY, 10),
                read(WALDEN, 3, NOON_DAY_10 - 2 * DAY, 10),
                read(WALDEN, 4, NOON_DAY_10 - 4 * DAY, 10));
        assertEquals(3, s.streakDays);
    }

    @Test public void streakStillCountsWhenTodayHasNoReadingYet() {
        JournalSummary s = summarize(
                read(WALDEN, 1, NOON_DAY_10 - DAY, 10),
                read(WALDEN, 2, NOON_DAY_10 - 2 * DAY, 10));
        assertEquals(2, s.streakDays);
    }

    @Test public void streakIsZeroAfterAMissedDay() {
        JournalSummary s = summarize(read(WALDEN, 1, NOON_DAY_10 - 2 * DAY, 10));
        assertEquals(0, s.streakDays);
    }

    @Test public void bookProgressCountsDistinctPages() {
        JournalSummary s = summarize(
                read(CANDIDE, 1, NOON_DAY_10 - 100, 30),
                read(CANDIDE, 1, NOON_DAY_10 - 50, 30),
                read(CANDIDE, 2, NOON_DAY_10 - 10, 30));
        BookStat candide = s.books.get(0);
        assertEquals(CANDIDE, candide.book);
        assertEquals(90, candide.seconds);
        assertEquals(0.04, candide.progress, 1e-9);
        assertEquals(NOON_DAY_10 - 10, candide.lastRead);
    }

    @Test public void booksAreSortedByMostRecentReadAndUnreadBooksLeftOut() {
        JournalSummary s = summarize(
                read(WALDEN, 1, NOON_DAY_10 - 10, 60),
                read(CANDIDE, 1, NOON_DAY_10 - 500, 60));
        assertEquals(Arrays.asList(WALDEN, CANDIDE), titles(s));
        JournalSummary only = summarize(read(WALDEN, 1, NOON_DAY_10, 60));
        assertEquals(1, only.books.size());
    }

    @Test public void progressNeverExceedsWholeBook() {
        Book tiny = new Book(3, "Court", "X", 1);
        JournalSummary s = ReadingJournal.summarize(Arrays.asList(tiny),
                Arrays.asList(new PageRead(3, 1, NOON_DAY_10, 30), new PageRead(3, 2, NOON_DAY_10, 30)), NOON_DAY_10, 0);
        assertEquals(1.0, s.books.get(0).progress, 1e-9);
    }

    @Test public void bookWithUnknownPageCountHasNoProgress() {
        Book unknown = new Book(4, "Inconnu", "X", 0);
        JournalSummary s = ReadingJournal.summarize(Arrays.asList(unknown),
                Arrays.asList(new PageRead(4, 1, NOON_DAY_10, 60)), NOON_DAY_10, 0);
        assertEquals(0.0, s.books.get(0).progress, 1e-9);
    }

    @Test public void readsOfUnknownBooksCountAsTimeButListNoBook() {
        JournalSummary s = summarize(new PageRead(99, 1, NOON_DAY_10, 50));
        assertEquals(0, s.books.size());
        assertEquals(50, s.todaySeconds);
    }

    private static List<Book> titles(JournalSummary s) {
        List<Book> out = new ArrayList<>();
        for (BookStat b : s.books) out.add(b.book);
        return out;
    }
}
