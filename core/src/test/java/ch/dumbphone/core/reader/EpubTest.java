package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.Test;

public class EpubTest {
    private static InputStream xml(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test public void theContainerNamesThePackageFile() throws IOException {
        String container = "<?xml version=\"1.0\"?><container version=\"1.0\" "
                + "xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\"><rootfiles>"
                + "<rootfile full-path=\"OEBPS/content.opf\" media-type=\"application/oebps-package+xml\"/>"
                + "</rootfiles></container>";
        assertEquals("OEBPS/content.opf", EpubPackage.rootfile(xml(container)));
    }

    @Test public void thePackageGivesTitleAuthorAndReadingOrder() throws IOException {
        String opf = "<?xml version=\"1.0\"?><package xmlns=\"http://www.idpf.org/2007/opf\" version=\"2.0\">"
                + "<metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\">"
                + "<dc:title>Candide</dc:title><dc:creator>Voltaire</dc:creator><dc:creator>Autre</dc:creator>"
                + "</metadata><manifest>"
                + "<item id=\"c2\" href=\"text/chap%202.xhtml\" media-type=\"application/xhtml+xml\"/>"
                + "<item id=\"c1\" href=\"text/chap1.xhtml\" media-type=\"application/xhtml+xml\"/>"
                + "<item id=\"css\" href=\"../styles/a.css\" media-type=\"text/css\"/>"
                + "</manifest><spine><itemref idref=\"c1\"/><itemref idref=\"c2\"/><itemref idref=\"missing\"/>"
                + "</spine></package>";
        EpubPackage book = EpubPackage.parse(xml(opf), "OEBPS/content.opf");
        assertEquals("Candide", book.title);
        assertEquals("Voltaire", book.author);
        assertEquals(Arrays.asList("OEBPS/text/chap1.xhtml", "OEBPS/text/chap 2.xhtml"), book.spine);
    }

    @Test public void aBookWithoutTitleOrAuthorStillOpens() throws IOException {
        String opf = "<package><metadata/><manifest><item id=\"a\" href=\"a.html\"/></manifest>"
                + "<spine><itemref idref=\"a\"/></spine></package>";
        EpubPackage book = EpubPackage.parse(xml(opf), "content.opf");
        assertEquals("", book.title);
        assertEquals("", book.author);
        assertEquals(Arrays.asList("a.html"), book.spine);
    }

    @Test public void pathsAreResolvedAgainstTheirFolder() {
        assertEquals("OEBPS/text/a.xhtml", EpubPaths.resolve("OEBPS/content.opf", "text/a.xhtml"));
        assertEquals("styles/a.css", EpubPaths.resolve("OEBPS/text/a.xhtml", "../../styles/a.css"));
        assertEquals("OEBPS/img/b c.png", EpubPaths.resolve("OEBPS/text/a.xhtml", "../img/b%20c.png"));
        assertEquals("a.xhtml", EpubPaths.resolve("content.opf", "./a.xhtml#note"));
    }

    @Test public void ourStyleAndPagerGoAtTheEndOfTheHead() {
        assertEquals("<html><head><title>t</title>X</head><body/></html>",
                HeadInjection.into("<html><head><title>t</title></head><body/></html>", "X"));
        assertEquals("<html><HEAD>X</HEAD></html>", HeadInjection.into("<html><HEAD></HEAD></html>", "X"));
        assertEquals("<html xmlns=\"x\"><head>X</head><body/></html>",
                HeadInjection.into("<html xmlns=\"x\"><body/></html>", "X"));
        assertEquals("<head>X</head>plain", HeadInjection.into("plain", "X"));
    }

    @Test public void eachFileIsServedWithItsType() {
        assertEquals("application/xhtml+xml", ReaderMime.of("OEBPS/a.xhtml"));
        assertEquals("text/html", ReaderMime.of("a.HTM"));
        assertEquals("text/css", ReaderMime.of("s/a.css"));
        assertEquals("image/jpeg", ReaderMime.of("i/a.jpeg"));
        assertEquals("image/svg+xml", ReaderMime.of("i/a.svg"));
        assertEquals("application/octet-stream", ReaderMime.of("noextension"));
        assertTrue(ReaderMime.isPage("a.xhtml"));
        assertTrue(ReaderMime.isPage("a.html"));
        assertTrue(!ReaderMime.isPage("a.css"));
    }

    // --- positions

    @Test public void positionsRoundTripAndBadOnesStartTheBook() {
        assertEquals("3:0.25", new BookPosition(3, 0.25).encode());
        BookPosition read = BookPosition.decode("3:0.25");
        assertEquals(3, read.chapter);
        assertEquals(0.25, read.fraction, 1e-9);
        assertEquals(0, BookPosition.decode("bad").chapter);
        assertEquals(0, BookPosition.decode(null).chapter);
        assertEquals(0.0, BookPosition.decode("2:x").fraction, 1e-9);
        assertEquals(0, BookPosition.decode("x:0.5").chapter);
        assertEquals(0.5, BookPosition.decode("x:0.5").fraction, 1e-9);
        assertEquals(0.0, BookPosition.decode(null).fraction, 1e-9);
    }

    @Test public void overallProgressWeighsChaptersByTheirSize() {
        long[] sizes = {100, 300};
        assertEquals(0.0, BookPosition.overall(sizes, new BookPosition(0, 0)), 1e-9);
        assertEquals(0.125, BookPosition.overall(sizes, new BookPosition(0, 0.5)), 1e-9);
        assertEquals(0.625, BookPosition.overall(sizes, new BookPosition(1, 0.5)), 1e-9);
        assertEquals(0.0, BookPosition.overall(new long[0], new BookPosition(0, 0.5)), 1e-9);
    }

    @Test public void anOverallProgressFindsItsChapter() {
        long[] sizes = {100, 300};
        BookPosition p = BookPosition.locate(sizes, 0.625);
        assertEquals(1, p.chapter);
        assertEquals(0.5, p.fraction, 1e-9);
        assertEquals(0, BookPosition.locate(sizes, 0.1).chapter);
        assertEquals(0.4, BookPosition.locate(sizes, 0.1).fraction, 1e-9);
        assertEquals(1, BookPosition.locate(sizes, 1.0).chapter);
        assertEquals(1.0, BookPosition.locate(sizes, 1.0).fraction, 1e-9);
        assertEquals(0, BookPosition.locate(new long[0], 0.5).chapter);
    }

    @Test public void aPageIsFoundAgainFromItsShareOfTheChapter() {
        assertEquals(0, Pages.of(0.0, 10));
        assertEquals(3, Pages.of(0.3, 10));
        assertEquals(9, Pages.of(1.0, 10));
        assertEquals(0, Pages.of(0.5, 0));
        assertEquals(0.3, Pages.fraction(3, 10), 1e-9);
        assertEquals(0.0, Pages.fraction(0, 0), 1e-9);
    }

    @Test public void aNewLayoutOpensAtTheFirstCharacterThatWasOnThePage() {
        assertEquals("sumi-char-0", Pages.charAnchor("0"));
        assertEquals("sumi-char-12345", Pages.charAnchor("12345"));
    }

    @Test public void aPageWithoutTextGivesNoCharacterToOpenAt() {
        assertEquals("", Pages.charAnchor("-1"));
        assertEquals("", Pages.charAnchor("null"));
        assertEquals("", Pages.charAnchor(null));
        assertEquals("", Pages.charAnchor("12.5"));
        assertEquals("", Pages.charAnchor(""));
    }

    @Test public void severalSettingChangesInARowKeepTheSameCharacter() {
        LayoutAnchor kept = new LayoutAnchor();
        assertEquals(null, kept.reusable(1, 5));
        kept.opening(1, "sumi-char-40");
        assertEquals("sumi-char-40", kept.reusable(1, 5));
        kept.laidOut(7);
        assertEquals("sumi-char-40", kept.reusable(1, 7));
    }

    @Test public void aTurnedPageOrAnotherChapterAsksForANewCharacter() {
        LayoutAnchor kept = new LayoutAnchor();
        kept.opening(1, "sumi-char-40");
        kept.laidOut(7);
        assertEquals(null, kept.reusable(1, 8));
        assertEquals(null, kept.reusable(2, 7));
        kept.laidOut(9);
        assertEquals(null, kept.reusable(1, 9));
        assertEquals("sumi-char-40", kept.reusable(1, 7));
    }

    @Test public void readingTimeIgnoresGlancesAndLongPauses() {
        assertEquals(0, ReadTimer.seconds(4_999));
        assertEquals(5, ReadTimer.seconds(5_000));
        assertEquals(42, ReadTimer.seconds(42_400));
        assertEquals(120, ReadTimer.seconds(600_000));
    }

    @Test public void koreaderProgressIsReadFromItsSidecar() {
        assertEquals(0.263, KoreaderSidecar.percentFinished("    [\"percent_finished\"] = 0.263,\n"), 1e-9);
        assertEquals(1.0, KoreaderSidecar.percentFinished("[\"percent_finished\"] = 1,"), 1e-9);
        assertEquals(-1.0, KoreaderSidecar.percentFinished("[\"doc_pages\"] = 346,"), 1e-9);
        assertTrue(KoreaderSidecar.percentFinished(null) < 0);
    }
}
