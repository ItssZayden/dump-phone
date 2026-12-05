package ch.dumbphone.core.reader;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import ch.dumbphone.core.Durations;
import org.junit.Test;

public class StatusTest {
    private static final long[] SIZES = {1000, 3000, 6000};
    private static final String TAB = String.valueOf((char) 9);
    private static final String NEWLINE = String.valueOf((char) 10);

    // --- pages of the whole book: real for the chapters laid out, guessed from their text for the others

    /** Only {@code chapter} was laid out, on {@code pages} pages. */
    private static BookPages laidOut(long[] text, int chapter, int pages) {
        int[] known = new int[text.length];
        known[chapter] = pages;
        return BookPages.of(text, known);
    }

    @Test public void chaptersNotLaidOutAreGuessedFromThoseThatWere() {
        BookPages book = laidOut(SIZES, 1, 6); // 6 pages for 3000 letters: 2 pages per 1000
        assertEquals(2, book.pages(0));
        assertEquals(12, book.pages(2));
        assertEquals(20, book.total());
        assertEquals(5, book.number(1, 2)); // 2 pages before, then the third page of this chapter
    }

    @Test public void eachChapterLaidOutGivesItsRealPagesAndTheGuessFollowsThemAll() {
        BookPages book = BookPages.of(SIZES, new int[] {5, 6, 0});
        assertEquals(5, book.pages(0));
        assertEquals(17, book.pages(2)); // 11 pages for 4000 letters: 16.5 for 6000
        assertEquals(28, book.total());
    }

    @Test public void theGuessNeverPutsThePageOutsideTheBook() {
        BookPages two = laidOut(new long[] {10, 10}, 1, 5);
        assertEquals(10, two.number(1, 4));
        assertEquals(10, two.total());
        BookPages empty = laidOut(new long[] {0, 0}, 0, 3);
        assertEquals(1, empty.number(0, 0));
        assertEquals(3, empty.total());
        assertEquals(3, laidOut(new long[] {0, 10}, 0, 3).total());
        assertEquals(20, laidOut(new long[] {1, 9}, 0, 2).total());
        assertEquals(2, laidOut(new long[] {10, 10}, 0, 1).total());
        assertEquals(100, laidOut(new long[] {10, 100}, 0, 10).pages(1));
        assertEquals(1, BookPages.of(new long[] {10, 10}, new int[] {1, 3}).pages(0));
    }

    @Test public void aPageOfTheBookIsFoundInItsChapter() {
        BookPages book = laidOut(SIZES, 1, 6); // 2, 6 and 12 pages
        assertPlace(0, 0, book.at(1));
        assertPlace(0, 0.5, book.at(2));
        assertPlace(1, 0, book.at(3));
        assertPlace(2, 11 / 12.0, book.at(20));
        assertPlace(2, 1, book.at(999));
        assertPlace(0, 0, book.at(0));
        assertPlace(1, 0, laidOut(new long[] {0, 10}, 1, 4).at(1));
    }

    private static void assertPlace(int chapter, double fraction, BookPosition at) {
        assertEquals(chapter, at.chapter);
        assertEquals(fraction, at.fraction, 1e-9);
    }

    @Test public void theLengthOfAChapterIsItsTextWithoutMarkup() {
        String html = "<html><head><title>Titre long</title><style>p { x: y; }</style></head>"
                + "<body class='c'><p id=\"a\">Un  mot</p>\n\n<p>de&nbsp;plus</p></body></html>";
        assertEquals("Un mot de plus".length(), HtmlText.letters(html));
        assertEquals("sans corps".length(), HtmlText.letters("sans <b>corps</b>"));
        assertEquals(0, HtmlText.letters(""));
        assertEquals(1, HtmlText.letters("  a"));
        assertEquals(2, HtmlText.letters("a <b class="));
        assertEquals(3, HtmlText.letters("a &amp"));
    }

    // --- how fast this book is read

    @Test public void theSpeedIsTheAverageTimeOfThePagesLoggedForThisBook() {
        String log = ReadingLog.bookLine("a", "A", "X") + ReadingLog.bookLine("b", "B", "Y")
                + ReadingLog.readLine("a", 100, 30, 0.1) + ReadingLog.readLine("a", 200, 50, 0.2)
                + ReadingLog.readLine("b", 300, 120, 0.3);
        assertEquals(40, ReadingSpeed.of(log, "a").secondsPerPage());
        assertEquals(120, ReadingSpeed.of(log, "b").secondsPerPage());
        String damaged = log + String.join(TAB, "read", "a", "400", "x", "0.4") + NEWLINE
                + String.join(TAB, "seen", "a", "400", "99", "0.4");
        assertEquals(40, ReadingSpeed.of(damaged, "a").secondsPerPage());
    }

    @Test public void aBookNotYetReadHasTheUsualSpeedUntilItsPagesAreRead() {
        ReadingSpeed none = ReadingSpeed.of("", "a");
        assertEquals(ReadingSpeed.USUAL, none.secondsPerPage());
        assertEquals(ReadingSpeed.USUAL, ReadingSpeed.of(null, "a").secondsPerPage());
        assertEquals(20, none.read(20).secondsPerPage());
        assertEquals(30, none.read(20).read(40).read(0).secondsPerPage());
        assertEquals(1, none.read(1).secondsPerPage());
    }

    // --- the status bar under the page

    @Test public void eachTapOnTheBarShowsOtherFigures() {
        StatusBar.Figures f = new StatusBar.Figures(0.42, laidOut(SIZES, 1, 6), 1, 2, 60);
        assertEquals("42 %", StatusBar.left(0, f));
        assertEquals("Chapitre : 3 p.", StatusBar.right(0, f));
        assertEquals("p. 5 / 20", StatusBar.left(1, f));
        assertEquals("Chapitre : 3 min", StatusBar.right(1, f));
        assertEquals("p. 5 / 20", StatusBar.left(2, f));
        assertEquals("Livre : " + Durations.human(15 * 60), StatusBar.right(2, f));
        assertEquals(1, StatusBar.next(0));
        assertEquals(2, StatusBar.next(1));
        assertEquals(0, StatusBar.next(2));
    }

    @Test public void lessThanAMinuteLeftIsShownAsOneMinute() {
        StatusBar.Figures f = new StatusBar.Figures(0.5, laidOut(new long[] {10}, 0, 10), 0, 8, 25);
        assertEquals("Chapitre : 1 min", StatusBar.right(1, f));
        StatusBar.Figures end = new StatusBar.Figures(1, laidOut(new long[] {10}, 0, 10), 0, 9, 25);
        assertEquals("Chapitre : 0 min", StatusBar.right(1, end));
    }

    @Test public void aModeKeptFromBeforeOrUnreadableStartsAgainAtTheFirst() {
        assertEquals(2, StatusBar.mode(2));
        assertEquals(0, StatusBar.mode(3));
        assertEquals(0, StatusBar.mode(-1));
    }

    @Test public void theMiddleShowsTheTimeAndTheBattery() {
        assertEquals("09:05  ·  85 %", StatusBar.clock(9, 5, 85));
    }

    @Test public void theTopMenuShowsTheTimeAndTheBatteryAsKoreader() {
        assertEquals("21:07 · 9%", StatusBar.menuClock(21, 7, 9));
    }

    @Test public void eachModeHasANameForTheMenu() {
        assertEquals(StatusBar.MODES, StatusBar.labels().length);
        assertEquals("Pourcentage du livre, pages du chapitre", StatusBar.labels()[0]);
        assertEquals("Page du livre, temps du chapitre", StatusBar.labels()[1]);
        assertEquals("Page du livre, temps du livre", StatusBar.labels()[2]);
    }

    // --- going to a place in the book

    @Test public void aPlaceIsTypedAsAPageOrAShareOrChosenWithTheSlider() {
        BookPages book = laidOut(SIZES, 1, 6);
        assertPlace(1, 0, GoTo.where("3", 0.9, SIZES, book));
        assertPlace(2, 1 / 6.0, GoTo.where("50 %", 0.9, SIZES, book));
        assertPlace(2, 1 / 6.0, GoTo.where(" 50% ", 0.9, SIZES, book));
        assertPlace(2, 1, GoTo.where("150 %", 0.9, SIZES, book));
        assertPlace(0, 0, GoTo.where("-5 %", 0.9, SIZES, book));
        assertPlace(0, 1, GoTo.where(" ", 0.1, SIZES, book));
    }

    @Test public void wordsAreNoPlace() {
        BookPages book = laidOut(SIZES, 1, 6);
        assertNull(GoTo.where("page", 0.5, SIZES, book));
        assertNull(GoTo.where("%", 0.5, SIZES, book));
        assertNull(GoTo.where(null, 0.5, SIZES, book));
    }

    // --- chapter marks on the progress line

    @Test public void eachChapterAfterTheFirstMarksWhereItStarts() {
        assertArrayEquals(new double[] {0.1, 0.4}, BookPosition.marks(SIZES), 1e-9);
        assertArrayEquals(new double[0], BookPosition.marks(new long[] {5}), 1e-9);
        assertArrayEquals(new double[0], BookPosition.marks(new long[] {0, 0}), 1e-9);
    }

    @Test public void tooManyChaptersMakeNoMarks() {
        long[] many = new long[BookPosition.MOST_MARKS + 2];
        java.util.Arrays.fill(many, 1);
        assertEquals(0, BookPosition.marks(many).length);
        long[] enough = new long[BookPosition.MOST_MARKS + 1];
        java.util.Arrays.fill(enough, 1);
        assertEquals(BookPosition.MOST_MARKS, BookPosition.marks(enough).length);
    }
}
