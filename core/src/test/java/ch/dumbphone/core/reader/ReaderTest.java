package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ch.dumbphone.core.journal.Book;
import ch.dumbphone.core.journal.BookStat;
import ch.dumbphone.core.journal.JournalSummary;
import ch.dumbphone.core.journal.ReadingJournal;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class ReaderTest {
    // --- reading log, read by Onde's journal

    @Test public void theLogBecomesBooksAndReadsForTheJournal() {
        String log = ReadingLog.bookLine("candide.epub", "Candide", "Voltaire")
                + ReadingLog.readLine("candide.epub", 1_000, 60, 0.25)
                + ReadingLog.readLine("candide.epub", 2_000, 30, 0.5)
                + ReadingLog.bookLine("candide.epub", "Candide", "Voltaire")
                + "garbage line\n"
                + ReadingLog.readLine("unknown.epub", 3_000, 10, 0.1);
        ReadingLog.Parsed parsed = ReadingLog.parse(log);
        assertEquals(1, parsed.books.size());
        Book book = parsed.books.get(0);
        assertEquals("Candide", book.title);
        assertEquals("Voltaire", book.authors);
        assertEquals(0.5, book.knownProgress, 1e-9);
        assertEquals(2, parsed.reads.size());
        assertEquals(book.id, parsed.reads.get(0).bookId);
        assertEquals(1_000, parsed.reads.get(0).startEpochSeconds);
        assertEquals(60, parsed.reads.get(0).durationSeconds);
        assertTrue(book.id >= ReadingLog.FIRST_ID);
    }

    @Test public void tabsAndNewLinesInTitlesCannotBreakTheLog() {
        String log = ReadingLog.bookLine("a.epub", "Un\ttitre\nlong", "X");
        assertEquals("Un titre long", ReadingLog.parse(log).books.get(0).title);
    }

    @Test public void nothingLoggedIsAnEmptyJournal() {
        assertTrue(ReadingLog.parse(null).books.isEmpty());
        assertTrue(ReadingLog.parse("").reads.isEmpty());
    }

    @Test public void theJournalUsesTheProgressTheReaderKnows() {
        Book book = new Book(7, "Candide", "Voltaire", 1000, 0.42);
        JournalSummary s = ReadingJournal.summarize(Collections.singletonList(book),
                Collections.singletonList(new ch.dumbphone.core.journal.PageRead(7, 1, 100, 120)), 200, 0);
        BookStat stat = s.books.get(0);
        assertEquals(0.42, stat.progress, 1e-9);
    }

    // --- settings and style

    @Test public void settingsRoundTripAndStepWithinTheirRange() {
        ReaderSettings s = ReaderSettings.decode(null);
        assertEquals(ReaderSettings.DEFAULT.encode(), s.encode());
        ReaderSettings bigger = s.withSize(+1);
        assertEquals(s.size + 1, bigger.size);
        assertEquals(bigger.encode(), ReaderSettings.decode(bigger.encode()).encode());
        assertEquals(ReaderSettings.SIZES.length - 1, s.withSize(+99).size);
        assertEquals(0, s.withSize(-99).size);
        ReaderSettings all = s.withSpacing(7).withMargin(8).withVertical(0).withWeight(3);
        assertEquals("v3 NOTO_SERIF 6 7 8 0 3 1 0 1 2", all.encode());
        assertEquals(all.encode(), ReaderSettings.decode(all.encode()).encode());
        assertEquals(s.encode(), s.withSpacing(99).withMargin(-1).withVertical(99).withWeight(-1).encode());
        assertEquals(ReaderFont.INTER, s.withFont(ReaderFont.INTER).font);
        assertEquals(ReaderSettings.DEFAULT.encode(), ReaderSettings.decode("1 2").encode());
        assertEquals(ReaderSettings.DEFAULT.encode(), ReaderSettings.decode("NOPE 99 0 0").encode());
    }

    @Test public void theMenuNamesEachStepAndCyclesTheFonts() {
        assertEquals(ReaderFont.INTER, ReaderFont.NOTO_SERIF.next());
        assertEquals(ReaderFont.NOTO_SERIF, ReaderFont.SYSTEM.next());
        ReaderSettings s = ReaderSettings.DEFAULT;
        assertEquals("1,5", s.spacingLabel());
        assertEquals("20 px", s.marginLabel());
        assertEquals("20 px", s.verticalLabel());
        assertEquals("normale", s.weightLabel());
        assertEquals("2", s.withSpacing(7).spacingLabel());
        assertEquals("+3", s.withWeight(3).weightLabel());
        assertEquals("0 px", s.withVertical(0).verticalLabel());
        assertEquals(ReaderSettings.SPACINGS.length, ReaderSettings.spacingLabels().length);
        assertEquals("1,2", ReaderSettings.spacingLabels()[0]);
        assertEquals("44 px", ReaderSettings.marginLabels()[ReaderSettings.MARGINS.length - 1]);
        assertEquals("12 px", ReaderSettings.sizeLabels()[0]);
        assertEquals("32 px", ReaderSettings.sizeLabels()[ReaderSettings.SIZES.length - 1]);
        assertEquals("36 px", ReaderSettings.verticalLabels()[ReaderSettings.VERTICALS.length - 1]);
        assertEquals("+1", ReaderSettings.weightLabels()[1]);
    }

    @Test public void theStyleCarriesTheSettingsAndTheTheme() {
        ReaderSettings s = ReaderSettings.DEFAULT;
        String css = ReaderCss.of(s, 0xFFF6F0E6, 0xFF2B2420, 0xFFAF52DE);
        assertTrue(css.contains("font-size: " + ReaderSettings.SIZES[s.size] + "px !important"));
        assertTrue(css.contains("line-height: " + ReaderSettings.SPACINGS[s.spacing] + " !important"));
        assertTrue(css.contains("padding: 20px 20px 20px;"));
        assertTrue(ReaderCss.of(s.withVertical(1).withMargin(0), 0, 0, 0).contains("padding: 4px 4px 4px;"));
        assertTrue(ReaderCss.of(s.withVertical(0).withMargin(8), 0, 0, 0).contains("padding: 0px 44px 0px;"));
        assertFalse(css.contains("text-stroke"));
        assertTrue(ReaderCss.of(s.withWeight(2), 0, 0, 0).contains("body, body * { -webkit-text-stroke: 0.4px; }"));
        assertTrue(css.contains("background: #f6f0e6"));
        assertTrue(css.contains("color: #2b2420 !important"));
        assertTrue(css.contains("'Noto Serif'"));
        assertTrue(css.contains("/__sumiflow/fonts/NotoSerif-Regular.ttf"));
        assertFalse(ReaderCss.of(s.withFont(ReaderFont.SYSTEM), 0, 0, 0).contains("font-family: 'Noto Serif'"));
        assertTrue(ReaderCss.of(s.withFont(ReaderFont.INTER), 0, 0, 0).contains("font-family: 'Inter'"));
    }

    @Test public void textIsJustifiedOrSetLeftWithoutGaps() {
        ReaderSettings justified = ReaderSettings.DEFAULT;
        assertTrue(justified.justified);
        assertEquals("Justifié", justified.alignmentLabel());
        assertTrue(ReaderCss.of(justified, 0, 0, 0).contains("body p { text-align: justify; }"));
        ReaderSettings left = justified.nextAlignment();
        assertFalse(left.justified);
        assertEquals("À gauche", left.alignmentLabel());
        assertTrue(ReaderCss.of(left, 0, 0, 0).contains("html body, body p { text-align: left; }"));
        assertEquals(left.encode(), ReaderSettings.decode(left.encode()).encode());
        assertTrue(left.nextAlignment().justified);
        assertFalse(left.withSize(1).withSpacing(0).withMargin(0).withVertical(0).withWeight(1)
                .withFont(ReaderFont.INTER).justified);
    }

    @Test public void theTopAndTheBottomMarginsAreSetApartOrTogether() {
        ReaderSettings s = ReaderSettings.DEFAULT;
        assertEquals(s.vertical, s.bottom);
        ReaderSettings apart = s.withTop(1).withBottom(6);
        assertEquals(1, apart.vertical);
        assertEquals(6, apart.bottom);
        assertEquals("4 px", apart.verticalLabel());
        assertEquals("28 px", apart.bottomLabel());
        assertTrue(ReaderCss.of(apart.withMargin(0), 0, 0, 0).contains("padding: 4px 4px 28px;"));
        ReaderSettings together = apart.withVertical(2);
        assertEquals(2, together.vertical);
        assertEquals(2, together.bottom);
        assertEquals(apart.encode(), apart.withBottom(99).withTop(-1).encode());
        assertEquals(apart.encode(), ReaderSettings.decode(apart.encode()).encode());
    }

    @Test public void wordSpacingWidensOrNarrowsTheGapsBetweenWords() {
        ReaderSettings s = ReaderSettings.DEFAULT;
        assertEquals(new String[] {"Petit", "Moyen", "Grand"}.length, ReaderSettings.wordLabels().length);
        assertEquals("Moyen", ReaderSettings.wordLabels()[s.words]);
        assertFalse(ReaderCss.of(s, 0, 0, 0).contains("word-spacing"));
        assertTrue(ReaderCss.of(s.withWords(0), 0, 0, 0).contains("body, body * { word-spacing: -0.08em !important; }"));
        assertTrue(ReaderCss.of(s.withWords(2), 0, 0, 0).contains("body, body * { word-spacing: 0.15em !important; }"));
        assertEquals(s.encode(), s.withWords(3).withWords(-1).encode());
    }

    @Test public void contrastFadesTheTextTowardThePageOrMakesItFullyDarkOrLight() {
        ReaderSettings s = ReaderSettings.DEFAULT;
        assertEquals("Normal", ReaderSettings.contrastLabels()[s.contrast]);
        assertEquals(4, ReaderSettings.contrastLabels().length);
        int paper = 0xFFF6F0E6;
        int ink = 0xFF2B2420;
        assertTrue(ReaderCss.of(s, paper, ink, 0).contains("color: #2b2420 !important"));
        assertTrue(ReaderCss.of(s.withContrast(3), paper, ink, 0xFF123456).contains("color: #000000 !important"));
        assertTrue(ReaderCss.of(s.withContrast(0), paper, ink, 0).contains("color: #726b65 !important"));
        assertTrue(ReaderCss.of(s.withContrast(1), paper, ink, 0).contains("color: #504944 !important"));
        assertTrue(ReaderCss.of(s.withContrast(3), 0xFF000000, 0xFFB4B4B4, 0).contains("color: #ffffff !important"));
        // a page just at the middle grey, or a dark one, counts as dark: the text is white
        assertTrue(ReaderCss.of(s.withContrast(3), 0xFF808080, ink, 0xFF123456).contains("color: #ffffff !important"));
        assertTrue(ReaderCss.of(s.withContrast(3), 0xFF202020, ink, 0xFF123456).contains("color: #ffffff !important"));
        assertTrue(ReaderCss.of(s.withContrast(3), 0xFF818080, ink, 0xFF123456).contains("color: #000000 !important"));
        assertEquals(s.encode(), s.withContrast(4).withContrast(-1).encode());
    }

    @Test public void settingsKeptBeforeTheNewStepsKeepTheirValues() {
        ReaderSettings old = ReaderSettings.decode("v2 INTER 6 7 8 2 3 0");
        assertEquals("v3 INTER 6 7 8 2 3 0 2 1 2", old.encode());
        assertEquals(ReaderSettings.DEFAULT.encode(), ReaderSettings.decode("v2 INTER 6 7 8 2 3 0 1").encode());
        assertEquals(ReaderSettings.DEFAULT.encode(), ReaderSettings.decode("v3 INTER 6 7 8 2 3 0 2 9 2").encode());
        assertEquals(ReaderSettings.DEFAULT.encode(), ReaderSettings.decode("v3 INTER 6 7 8 2 3 0 2 1 x").encode());
    }

    // --- taps

    @Test public void tapsOnTheSidesTurnPagesAndTheMiddleOpensTheMenu() {
        assertEquals(TapZone.BACK, TapZone.of(10, 300, false));
        assertEquals(TapZone.MENU, TapZone.of(150, 300, false));
        assertEquals(TapZone.FORWARD, TapZone.of(290, 300, false));
        assertEquals(TapZone.FORWARD, TapZone.of(10, 300, true));
        assertEquals(TapZone.BACK, TapZone.of(290, 300, true));
        assertEquals(TapZone.MENU, TapZone.of(100, 300, false));
        assertEquals(TapZone.FORWARD, TapZone.of(200, 300, false));
    }

    // --- manga

    @Test public void onlyImagesArePagesInNaturalOrder() {
        assertEquals(Arrays.asList("ch1/2.jpg", "ch1/10.png", "x.webp", "y.JPEG", "z.gif"),
                MangaPages.images(Arrays.asList("ch1/10.png", "__MACOSX/ch1/._2.jpg", "ch1/2.jpg", "info.txt",
                        "ch1/", ".hidden.jpg", "ch1/.thumb.jpg", "x.webp", "y.JPEG", "z.gif")));
    }

    @Test public void chaptersAreArchivesOrFoldersInNaturalOrder() {
        assertEquals(Arrays.asList("Tome 2.cbz", "Tome 3", "Tome 10.cbz"),
                MangaPages.chapters(Arrays.asList("Tome 10.cbz", "notes.txt", "Tome 2.cbz", "Tome 3/", ".cache/")));
    }

    @Test public void turningPagesCrossesChaptersAndStopsAtTheEnds() {
        MangaPosition p = new MangaPosition(0, 8);
        assertEquals("0:9", p.next(10, 3).encode());
        assertEquals("1:0", new MangaPosition(0, 9).next(10, 3).encode());
        assertNull(new MangaPosition(2, 9).next(10, 3));
        assertEquals("0:7", p.previous().encode());
        assertEquals("0:" + MangaPosition.LAST, new MangaPosition(1, 0).previous().encode());
        assertNull(new MangaPosition(0, 0).previous());
        assertEquals(9, new MangaPosition(0, MangaPosition.LAST).pageIn(10));
        assertEquals(4, new MangaPosition(0, 4).pageIn(10));
        assertEquals(9, new MangaPosition(0, 40).pageIn(10));
    }

    @Test public void aSeriesIsReadChapterByChapter() {
        assertEquals(0.5, new MangaPosition(1, 4).progress(10, 3), 1e-9);
        assertEquals(1.0, new MangaPosition(2, 9).progress(10, 3), 1e-9);
        assertEquals(0.0, new MangaPosition(0, 0).progress(0, 0), 1e-9);
    }

    @Test public void mangaPositionsAndModesAreStored() {
        assertEquals("2:5", MangaPosition.decode("2:5").encode());
        assertEquals("0:0", MangaPosition.decode("x").encode());
        assertEquals("0:0", MangaPosition.decode(null).encode());
        assertEquals(MangaMode.PAGES, MangaMode.decode(null));
        assertEquals(MangaMode.SCROLL, MangaMode.decode("SCROLL"));
        assertEquals(MangaMode.SCROLL, MangaMode.PAGES.other());
        assertEquals(MangaMode.PAGES, MangaMode.SCROLL.other());
    }

    @Test public void aSeriesSaysWhereItsReaderStands() {
        assertEquals("Chapitre 3 sur 12", MangaPosition.status("2:5", 12));
        assertEquals("Chapitre 1 sur 12", MangaPosition.status("0:0", 12));
        assertEquals("Pas commencé · 12 chapitres", MangaPosition.status(null, 12));
        assertEquals("Vide", MangaPosition.status("2:5", 0));
    }
}
