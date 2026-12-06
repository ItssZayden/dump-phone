package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ch.dumbphone.core.journal.Book;
import ch.dumbphone.core.journal.PageRead;
import ch.dumbphone.core.journal.ReadingJournal;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

/** The edges of the reader's rules: boundaries, odd input, first-wins choices. */
public class ReaderEdgesTest {
    private static final long[] SIZES = {100, 300};

    @Test public void aProgressOfZeroIsKnownNotMissing() {
        Book book = new Book(1, "T", "A", 10, 0);
        PageRead read = new PageRead(1, 3, 100, 120);
        assertEquals(0.0, ReadingJournal.summarize(Collections.singletonList(book),
                Arrays.asList(read, new PageRead(1, 4, 200, 120)), 300, 0).books.get(0).progress, 1e-9);
    }

    @Test public void pastTheLastChapterIsTheEnd() {
        assertEquals(1.0, BookPosition.overall(SIZES, new BookPosition(2, 0.5)), 1e-9);
    }

    @Test public void aChapterBoundaryBelongsToTheChapterBefore() {
        BookPosition p = BookPosition.locate(SIZES, 0.25);
        assertEquals(0, p.chapter);
        assertEquals(1.0, p.fraction, 1e-9);
    }

    @Test public void emptyChaptersAreSkippedAndTinyOnesKept() {
        assertEquals(1, BookPosition.locate(new long[] {0, 100}, 0).chapter);
        BookPosition tiny = BookPosition.locate(new long[] {1, 100}, 0.5 / 101);
        assertEquals(0, tiny.chapter);
        assertEquals(0.5, tiny.fraction, 1e-9);
    }

    @Test public void beyondTheEndIsTheLastPageOfTheLastChapter() {
        BookPosition p = BookPosition.locate(SIZES, 1.5);
        assertEquals(1, p.chapter);
        assertEquals(1.0, p.fraction, 1e-9);
        assertEquals(0, BookPosition.locate(new long[] {100}, 2.0).chapter);
        assertEquals(1.0, BookPosition.locate(new long[] {100}, 2.0).fraction, 1e-9);
        assertEquals("0:0.0", BookPosition.locate(new long[0], 0.5).encode());
    }

    @Test public void theFirstPackageFileAndTheFirstTitleWin() throws IOException {
        String container = "<container><rootfiles><rootfile full-path=\"a.opf\"/><rootfile full-path=\"b.opf\"/>"
                + "</rootfiles></container>";
        assertEquals("a.opf", EpubPackage.rootfile(new ByteArrayInputStream(container.getBytes(StandardCharsets.UTF_8))));
        String opf = "<package><metadata><title>Un</title><title>Deux</title></metadata><manifest/><spine/></package>";
        assertEquals("Un", EpubPackage.parse(new ByteArrayInputStream(opf.getBytes(StandardCharsets.UTF_8)), "c.opf").title);
    }

    @Test public void anchorsAreDropped() {
        assertEquals("text", EpubPaths.resolve("text/a.xhtml", "#note"));
        assertEquals("text/b.xhtml", EpubPaths.resolve("text/a.xhtml", "b.xhtml#n"));
    }

    @Test public void aHeadRightAtTheStartStillGetsTheStyle() {
        assertEquals("X</head>", HeadInjection.into("</head>", "X"));
    }

    @Test public void goingBackFromTheSecondPageStaysInTheChapter() {
        assertEquals("1:0", new MangaPosition(1, 1).previous().encode());
    }

    @Test public void progressThroughAOneChapterSeries() {
        assertEquals(0.5, new MangaPosition(0, 4).progress(10, 1), 1e-9);
        assertEquals(0.0, new MangaPosition(0, 4).progress(0, 3), 1e-9);
    }

    @Test public void theStyleNamesABundledFontOnlyAndSpacesItsColumns() {
        String noto = ReaderCss.of(ReaderSettings.DEFAULT, 0, 0, 0);
        assertTrue(noto.contains("font-family: 'Noto Serif' !important;"));
        assertTrue(noto.contains("-webkit-column-gap: 40px"));
        assertFalse(ReaderCss.of(ReaderSettings.DEFAULT.withFont(ReaderFont.SYSTEM), 0, 0, 0).contains("font-family:"));
    }

    @Test public void eachSettingMustBeInItsRange() {
        String fallback = ReaderSettings.DEFAULT.encode();
        // kept before more steps: each old step is the same value in the new lists, top and bottom as the sides
        assertEquals("v3 NOTO_SERIF 2 1 2 3 0 1 3 1 2", ReaderSettings.decode("NOTO_SERIF 0 0 0").encode());
        assertEquals("v3 INTER 13 5 6 6 0 0 6 1 2", ReaderSettings.decode("INTER 10 2 2 0").encode());
        assertEquals("v3 NOTO_SERIF 6 3 4 5 0 1 5 1 2", ReaderSettings.decode("NOTO_SERIF 4 1 1 1").encode());
        assertEquals(fallback, ReaderSettings.decode("NOTO_SERIF 4 1 1 1 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOTO_SERIF 16 0 0 0 0 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOTO_SERIF 0 8 0 0 0 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOTO_SERIF 0 0 9 0 0 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOTO_SERIF 0 0 0 8 0 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOTO_SERIF 0 0 0 0 4 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOTO_SERIF 0 0 0 0 -1 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOTO_SERIF 0 0 0 -1 0 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOPE 0 0 0 0 0 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v3 NOTO_SERIF 0 0 0 0 0 1").encode());
        assertEquals(fallback, ReaderSettings.decode("v2 NOTO_SERIF x 0 0 0 0 1").encode());
        assertEquals("v3 NOTO_SERIF 0 0 0 0 0 0 0 1 2", ReaderSettings.decode("v2 NOTO_SERIF 0 0 0 0 0 0").encode());
        assertEquals(fallback, ReaderSettings.decode("v3 NOTO_SERIF 0 0 0 0 0 1 8 0 0").encode());
        assertEquals(fallback, ReaderSettings.decode("v3 NOTO_SERIF 0 0 0 0 0 1 0 3 0").encode());
        assertEquals(fallback, ReaderSettings.decode("v3 NOTO_SERIF 0 0 0 0 0 1 0 0 4").encode());
        assertEquals(fallback, ReaderSettings.decode("v3 NOTO_SERIF 0 0 0 0 0 1 0 -1 0").encode());
        assertEquals("v3 NOTO_SERIF 0 0 0 0 0 1 7 2 3", ReaderSettings.decode("v3 NOTO_SERIF 0 0 0 0 0 1 7 2 3").encode());
        assertEquals(fallback, ReaderSettings.decode("NOTO_SERIF 11 1 1").encode());
        assertEquals(fallback, ReaderSettings.decode("NOTO_SERIF -1 1 1").encode());
        assertEquals(fallback, ReaderSettings.decode("NOTO_SERIF 4 3 1").encode());
        assertEquals(fallback, ReaderSettings.decode("NOTO_SERIF 4 1 3").encode());
    }

    @Test public void theLogKeepsPagesIdsAndIgnoresMisshapenLines() {
        String log = ReadingLog.bookLine("a", "A", "X") + ReadingLog.bookLine("b", "B", "Y")
                + ReadingLog.readLine("a", 1, 30, 0.25)
                + "read\ta\t1\t2\n"
                + "book\ta\t5\t6\t0.5\n";
        ReadingLog.Parsed parsed = ReadingLog.parse(log);
        assertEquals(2, parsed.books.size());
        assertEquals("A", parsed.books.get(0).title);
        assertEquals(ReadingLog.FIRST_ID + 1, parsed.books.get(1).id);
        assertEquals(0, parsed.books.get(0).pages);
        assertEquals(0.0, parsed.books.get(1).knownProgress, 1e-9);
        assertEquals(1, parsed.reads.size());
        assertEquals(250, parsed.reads.get(0).page);
    }
}
