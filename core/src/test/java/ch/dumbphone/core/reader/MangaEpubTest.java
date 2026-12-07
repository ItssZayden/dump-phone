package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import org.junit.Test;

public class MangaEpubTest {
    private static final String KUROKO_PAGE = "<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>Kuroko – Page 5"
            + "</title></head><body class=\"pdocTopic\"><div style=\"display:none;\"><a id=\"GBS.0006.01\"/></div>"
            + "<div>\n  <a id=\"top\"> </a>\n  <a id=\"div1\"> </a></div><div class=\"pdocImage\">"
            + "<img alt=\"9782820314970_005\" height=\"1200\" src=\"Images/9782820314970_005.jpg\" width=\"800\"/>"
            + "<a id=\"GBS.0006.02\"/></div>&#160;</body></html>";

    private static EpubPackage opf(String spine) throws IOException {
        String text = "<package xmlns=\"http://www.idpf.org/2007/opf\"><metadata/><manifest>"
                + "<item id=\"a\" href=\"a.xhtml\"/></manifest>" + spine + "<itemref idref=\"a\"/></spine></package>";
        return EpubPackage.parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), "OEBPS/v.opf");
    }

    @Test public void aMangaPackageReadsFromRightToLeft() throws IOException {
        assertTrue(opf("<spine page-progression-direction=\"rtl\" toc=\"ncx\">").rightToLeft);
        assertFalse(opf("<spine page-progression-direction=\"ltr\">").rightToLeft);
        assertFalse(opf("<spine>").rightToLeft);
    }

    @Test public void aPageWithOneImageAndNoTextGivesTheImagesPath() {
        assertEquals("EPUB/Images/9782820314970_005.jpg", ImagePages.image(KUROKO_PAGE, "EPUB/5-tpc-5.xhtml"));
        assertEquals("OEBPS/images/c.jpg", ImagePages.image("<body><div><IMG SRC='images/c.jpg'></div></body>",
                "OEBPS/p.xhtml"));
    }

    @Test public void aCoverDrawnInSvgCountsAsAnImage() {
        String svg = "<body><svg><image width=\"1\" xlink:href=\"../img/cover.jpg\"/></svg></body>";
        assertEquals("img/cover.jpg", ImagePages.image(svg, "text/cover.xhtml"));
        assertEquals("img/c.png", ImagePages.image("<body><svg><image href=\"../img/c.png\"/></svg></body>", "t/c.xhtml"));
    }

    @Test public void textOrSeveralImagesOrNoImageIsNotAnImagePage() {
        assertNull(ImagePages.image("<body><p>Il était une fois</p><img src=\"a.jpg\"/></body>", "p.xhtml"));
        assertNull(ImagePages.image("<body><img src=\"a.jpg\"/><img src=\"b.jpg\"/></body>", "p.xhtml"));
        assertNull(ImagePages.image("<body><p> </p></body>", "p.xhtml"));
        assertNull(ImagePages.image("<body><img alt=\"x\"/></body>", "p.xhtml"));
    }

    @Test public void theHeadsTitleIsNotText() {
        assertEquals("a.jpg", ImagePages.image("<html><head><title>Page 1</title></head><body><img src=\"a.jpg\">"
                + "</body></html>", "p.xhtml"));
    }

    @Test public void aBookOfImagePagesGivesItsImagesInReadingOrderBlankPagesLeftOut() {
        assertEquals(Arrays.asList("i/2.jpg", "i/1.jpg"), ImagePages.of(Arrays.asList("p2.xhtml", "blank.xhtml", "p1.xhtml"),
                Arrays.asList("<body><img src=\"i/2.jpg\"/></body>", "<body> </body>", "<body><img src=\"i/1.jpg\"/></body>")));
    }

    @Test public void oneTextPageOrNoImageAtAllMakesItABookOfText() {
        assertEquals(Collections.emptyList(), ImagePages.of(Arrays.asList("c.xhtml", "p.xhtml"),
                Arrays.asList("<body><img src=\"c.jpg\"/></body>", "<body><p>Chapitre premier</p></body>")));
        assertEquals(Collections.emptyList(), ImagePages.of(Arrays.asList("b.xhtml"), Arrays.asList("<body/>")));
        assertEquals(Collections.emptyList(), ImagePages.of(Collections.<String>emptyList(), Collections.<String>emptyList()));
    }

    @Test public void cbzEntriesAreNumberedInReadingOrderWithTheirKind() {
        assertEquals("001.jpg", CbzNames.entry(0, 63, "EPUB/Images/9782820314970_cover.JPG"));
        assertEquals("063.png", CbzNames.entry(62, 63, "a/b.png"));
        assertEquals("0999.jpeg", CbzNames.entry(998, 1200, "x.jpeg"));
        assertEquals("002.jpg", CbzNames.entry(1, 2, "images/sans-extension"));
        assertEquals("002.jpg", CbzNames.entry(1, 2, "dossier.v2/page"));
        assertEquals("001.png", CbzNames.entry(0, 1, "images/.png"));
    }

    @Test public void theCbzIsNamedAfterTheBookWithoutForbiddenSigns() {
        assertEquals("Kuroko's Basket, Tome 1 Extrait gratuit.cbz", CbzNames.file("Kuroko's Basket, Tome 1 : Extrait gratuit"));
        assertEquals("a b c.cbz", CbzNames.file(" a/b\\c*?\"<>| "));
        assertEquals("manga.cbz", CbzNames.file(" :: "));
    }

    @Test public void anExistingCbzIsNotOverwritten() {
        assertEquals("A.cbz", CbzNames.free("A.cbz", new HashSet<>(Arrays.asList("B.cbz"))));
        assertEquals("A (2).cbz", CbzNames.free("A.cbz", new HashSet<>(Arrays.asList("A.cbz"))));
        assertEquals("A (3).cbz", CbzNames.free("A.cbz", new HashSet<>(Arrays.asList("A.cbz", "A (2).cbz"))));
    }

    @Test public void zoomStaysBetweenTheWholePageAndFourTimes() {
        assertEquals(1f, PageZoom.clamp(0.5f), 0);
        assertEquals(4f, PageZoom.clamp(9f), 0);
        assertEquals(2.5f, PageZoom.clamp(2.5f), 0);
    }

    @Test public void thePointUnderTheFingersStaysThereWhileZooming() {
        // centre 240, finger at 100, no pan: zoom 1 to 2.5 moves the page by (240 - 100) * 1.5
        assertEquals(210f, PageZoom.pan(0, 100, 240, 1, 2.5f), 1e-4);
        // and back to 1 brings it home
        assertEquals(0f, PageZoom.pan(210, 100, 240, 2.5f, 1), 1e-4);
        assertEquals(30f, PageZoom.pan(30, 500, 240, 2, 2), 1e-4);
    }

    @Test public void aPageNeverLeavesAnEmptyBandItCouldCover() {
        assertEquals(0f, PageZoom.limit(50, 400, 480), 0);
        assertEquals(60f, PageZoom.limit(100, 600, 480), 0);
        assertEquals(-60f, PageZoom.limit(-100, 600, 480), 0);
        assertEquals(20f, PageZoom.limit(20, 600, 480), 0);
    }

    @Test public void fromRightToLeftTheSliderStartsOnTheRight() {
        assertEquals(62, PageSlider.mirror(0, 63, true));
        assertEquals(0, PageSlider.mirror(62, 63, true));
        assertEquals(5, PageSlider.mirror(5, 63, false));
        assertEquals("12 / 63", PageSlider.label(11, 63));
    }

    @Test public void aPlaceKeptByTheBookReaderBecomesThePageOfThatChapter() {
        // the book reader kept "chapter:fraction"; in an EPUB of scans, each chapter is one page
        MangaPosition was = MangaPosition.resume("12:0.4");
        assertEquals(0, was.chapter);
        assertEquals(12, was.page);
        assertEquals(7, MangaPosition.resume("7:1.0E-4").page);
        MangaPosition kept = MangaPosition.resume("0:5");
        assertEquals(0, kept.chapter);
        assertEquals(5, kept.page);
        assertEquals(0, MangaPosition.resume(null).page);
    }

    @Test public void thePackageReadsEachFieldOnlyFromItsOwnElement() throws IOException {
        String text = "<package xmlns=\"http://www.idpf.org/2007/opf\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\">"
                + "<metadata><dc:creator>Fujimaki</dc:creator><dc:title>Kuroko</dc:title></metadata><manifest>"
                + "<item id=\"toc\" href=\"toc.ncx\" media-type=\"text/xml\"/>"
                + "<item id=\"nav\" href=\"nav.xhtml\" properties=\"nav\"/>"
                + "<item id=\"cover\" href=\"cover.jpg\" properties=\"cover-image\"/>"
                + "<item id=\"a\" href=\"a.xhtml\"/></manifest>"
                + "<spine toc=\"toc\"><itemref idref=\"a\"/></spine></package>";
        EpubPackage book = EpubPackage.parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)), "v.opf");
        assertEquals("Kuroko", book.title);
        assertEquals("Fujimaki", book.author);
        assertEquals("", book.language);
        assertEquals("toc.ncx", book.ncx);
        assertEquals("nav.xhtml", book.nav);
    }

    @Test public void aPageInAnOpsSwitchIsItsSvgImageNotTheFallback() {
        String page = "<body><div><ops:switch xmlns:ops=\"http://www.idpf.org/2007/ops\" id=\"svgswitch0\">"
                + "<ops:case required-namespace=\"http://www.w3.org/2000/svg\"><svg viewBox=\"0 0 1200 1884\">"
                + "<image height=\"1884\" xlink:href=\"../images/0000.jpg\"/></svg></ops:case>"
                + "<ops:default> <img alt=\"generated image\" src=\"raster_001.jpeg\"/><a id=\"GBS.0001.02\"/>"
                + "</ops:default></ops:switch></div></body>";
        assertEquals("OPS/images/0000.jpg", ImagePages.image(page, "OPS/xhtml/page001.xhtml"));
        assertEquals(Arrays.asList("OPS/images/0000.jpg"), ImagePages.of(Arrays.asList("OPS/xhtml/page001.xhtml"),
                Arrays.asList(page)));
    }
}
