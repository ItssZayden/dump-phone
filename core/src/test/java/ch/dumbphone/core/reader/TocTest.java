package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class TocTest {
    private static InputStream xml(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private static final String OPF = "<package xmlns=\"http://www.idpf.org/2007/opf\"><metadata "
            + "xmlns:dc=\"http://purl.org/dc/elements/1.1/\"><dc:title>T</dc:title><dc:language>fr</dc:language>"
            + "</metadata><manifest><item id=\"ncx\" href=\"toc.ncx\" media-type=\"application/x-dtbncx+xml\"/>"
            + "<item id=\"nav\" href=\"nav.xhtml\" properties=\"nav scripted\" media-type=\"application/xhtml+xml\"/>"
            + "<item id=\"a\" href=\"text/a.xhtml\"/></manifest><spine toc=\"ncx\"><itemref idref=\"a\"/></spine></package>";

    @Test public void thePackageNamesItsLanguageAndItsTablesOfContents() throws IOException {
        EpubPackage p = EpubPackage.parse(xml(OPF), "OEBPS/content.opf");
        assertEquals("fr", p.language);
        assertEquals("OEBPS/toc.ncx", p.ncx);
        assertEquals("OEBPS/nav.xhtml", p.nav);
    }

    @Test public void aPackageWithoutTableOfContentsSaysSo() throws IOException {
        EpubPackage p = EpubPackage.parse(xml("<package><manifest/><spine/></package>"), "c.opf");
        assertEquals("", p.language);
        assertEquals(null, p.ncx);
        assertEquals(null, p.nav);
    }

    @Test public void anNcxGivesNestedEntries() throws IOException {
        String ncx = "<ncx xmlns=\"http://www.daisy.org/z3986/2005/ncx/\"><docTitle><text>Livre</text></docTitle>"
                + "<navMap><navPoint id=\"1\"><navLabel><text>Partie 1</text></navLabel><content src=\"text/a.xhtml\"/>"
                + "<navPoint id=\"2\"><navLabel><text> Chapitre 1 </text></navLabel>"
                + "<content src=\"text/a.xhtml#c1\"/></navPoint></navPoint>"
                + "<navPoint id=\"3\"><navLabel><text>Fin</text></navLabel><content src=\"text/b%20c.xhtml\"/></navPoint>"
                + "</navMap></ncx>";
        List<TocEntry> toc = TableOfContents.fromNcx(xml(ncx), "OEBPS/toc.ncx");
        assertEquals(3, toc.size());
        assertEquals("Partie 1", toc.get(0).title);
        assertEquals("OEBPS/text/a.xhtml", toc.get(0).path);
        assertEquals("", toc.get(0).anchor);
        assertEquals(0, toc.get(0).depth);
        assertEquals("Chapitre 1", toc.get(1).title);
        assertEquals("c1", toc.get(1).anchor);
        assertEquals(1, toc.get(1).depth);
        assertEquals("OEBPS/text/b c.xhtml", toc.get(2).path);
        assertEquals(0, toc.get(2).depth);
    }

    @Test public void anEpub3NavGivesItsTocListOnly() throws IOException {
        String nav = "<html xmlns=\"http://www.w3.org/1999/xhtml\" xmlns:epub=\"http://www.idpf.org/2007/ops\"><body>"
                + "<nav epub:type=\"landmarks\"><ol><li><a href=\"cover.xhtml\">Couverture</a></li></ol></nav>"
                + "<nav epub:type=\"toc\"><h1>Sommaire</h1><ol><li><a href=\"text/a.xhtml\">Un <em>début</em></a>"
                + "<ol><li><a href=\"text/a.xhtml#s\">Section</a></li></ol></li>"
                + "<li><span>Sans lien</span></li></ol></nav></body></html>";
        List<TocEntry> toc = TableOfContents.fromNav(xml(nav), "OEBPS/nav.xhtml");
        assertEquals(2, toc.size());
        assertEquals("Un début", toc.get(0).title);
        assertEquals(0, toc.get(0).depth);
        assertEquals("Section", toc.get(1).title);
        assertEquals("s", toc.get(1).anchor);
        assertEquals(1, toc.get(1).depth);
    }

    @Test public void theCurrentEntryIsTheLastOneAtOrBeforeTheChapter() {
        List<String> spine = Arrays.asList("a.xhtml", "b.xhtml", "c.xhtml", "d.xhtml");
        List<TocEntry> toc = Arrays.asList(new TocEntry("A", "a.xhtml", "", 0), new TocEntry("C", "c.xhtml", "", 0),
                new TocEntry("C2", "c.xhtml", "x", 1), new TocEntry("Z", "zz.xhtml", "", 0));
        assertEquals(0, TableOfContents.current(toc, spine, 1));
        assertEquals(2, TableOfContents.current(toc, spine, 2));
        assertEquals(2, TableOfContents.current(toc, spine, 3));
        assertEquals(-1, TableOfContents.current(toc.subList(1, 3), spine, 0));
        assertEquals(2, TableOfContents.chapterOf(toc.get(1), spine));
        assertEquals(-1, TableOfContents.chapterOf(toc.get(3), spine));
    }

    @Test public void aChapterIsNamedByTheTableOfContentsOrByItsNumber() {
        List<String> spine = Arrays.asList("a.xhtml", "b.xhtml");
        List<TocEntry> toc = Arrays.asList(new TocEntry("Préface", "a.xhtml", "", 0));
        assertEquals("Préface", TableOfContents.titleOf(toc, spine, 1));
        assertEquals("Chapitre 1", TableOfContents.titleOf(java.util.Collections.<TocEntry>emptyList(), spine, 0));
        assertTrue(TableOfContents.titleOf(toc, spine, 0).equals("Préface"));
    }
}
