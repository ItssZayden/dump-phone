package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class BookmarksSearchTest {
    // --- bookmarks

    @Test public void bookmarksRoundTripInReadingOrder() {
        List<Bookmark> marks = Bookmarks.add(Collections.<Bookmark>emptyList(), new Bookmark(new BookPosition(3, 0.5), "Trois · 40 %"));
        marks = Bookmarks.add(marks, new Bookmark(new BookPosition(1, 0.2), "Un · 10 %"));
        marks = Bookmarks.add(marks, new Bookmark(new BookPosition(3, 0.1), "Trois · 35 %"));
        List<Bookmark> read = Bookmarks.decode(Bookmarks.encode(marks));
        assertEquals(3, read.size());
        assertEquals("Un · 10 %", read.get(0).label);
        assertEquals("Trois · 35 %", read.get(1).label);
        assertEquals(3, read.get(2).at.chapter);
        assertEquals(0.5, read.get(2).at.fraction, 1e-9);
    }

    @Test public void markingTheSamePlaceTwiceKeepsOne() {
        List<Bookmark> marks = Bookmarks.add(Collections.<Bookmark>emptyList(), new Bookmark(new BookPosition(1, 0.25), "a"));
        assertEquals(1, Bookmarks.add(marks, new Bookmark(new BookPosition(1, 0.25), "b")).size());
    }

    @Test public void aBookmarkCanBeRemoved() {
        List<Bookmark> marks = Bookmarks.add(Collections.<Bookmark>emptyList(), new Bookmark(new BookPosition(1, 0.25), "a"));
        marks = Bookmarks.add(marks, new Bookmark(new BookPosition(2, 0), "b"));
        List<Bookmark> left = Bookmarks.remove(marks, 0);
        assertEquals(1, left.size());
        assertEquals("b", left.get(0).label);
        assertEquals(2, marks.size());
    }

    @Test public void brokenBookmarkLinesAreSkipped() {
        assertTrue(Bookmarks.decode(null).isEmpty());
        assertEquals(1, Bookmarks.decode("1:0.5\tUn\nnot a bookmark\n\n").size());
    }

    @Test public void labelsHaveNoTabOrNewLine() {
        List<Bookmark> marks = Bookmarks.add(Collections.<Bookmark>emptyList(), new Bookmark(new BookPosition(0, 0), "a\tb\nc"));
        assertEquals("a b c", Bookmarks.decode(Bookmarks.encode(marks)).get(0).label);
    }

    // --- search

    @Test public void searchReadsOnlyTheTextOfAChapter() {
        String html = "<html><head><title>Titre</title><style>p{}</style></head><body><p>Il  était\n"
                + "<em>une</em> fois&nbsp;&amp; l&#8217;autre &#x2014; fin</p><script>var x;</script></body></html>";
        // The head (its title) is not on the page: it is left out, so places count the same as on screen.
        assertEquals("Il était une fois & l’autre — fin", BookSearch.plainText(html));
        assertEquals("Haut du texte", BookSearch.plainText("<body><header>Haut</header> du texte</body>"));
    }

    @Test public void searchIgnoresCaseAndAccentsAndShowsAroundTheWord() {
        String plain = "Au début. Le docteur Grimesby Roylott, de Stoke Moran, entra. Puis Roylott repartit, très en colère.";
        List<BookSearch.Hit> hits = BookSearch.find(plain, "roylott", 10);
        assertEquals(2, hits.size());
        assertEquals(plain.indexOf("Roylott"), hits.get(0).offset);
        assertTrue(hits.get(0).snippet.contains("Grimesby Roylott, de Stoke"));
        assertTrue(hits.get(0).snippet.startsWith("…"));
        assertEquals(1, BookSearch.find(plain, "COLERE", 10).size());
        assertEquals(1, BookSearch.find(plain, "début", 10).size());
        assertEquals(1, BookSearch.find(plain, "roylott", 1).size());
    }

    @Test public void anEmptySearchFindsNothing() {
        assertTrue(BookSearch.find("abc", "  ", 10).isEmpty());
        assertTrue(BookSearch.find("abc", "z", 10).isEmpty());
    }

    @Test public void shortTextsAreShownWhole() {
        List<BookSearch.Hit> hits = BookSearch.find("Fin.", "fin", 10);
        assertEquals("Fin.", hits.get(0).snippet);
    }

    // --- highlight colour for search results

    @Test public void searchResultsAreTintedWithTheAccent() {
        String css = ReaderCss.of(ReaderSettings.DEFAULT, 0, 0, 0xFFAF52DE);
        assertTrue(css.contains("span.sumi-mark { background-color: rgba(175, 82, 222, 0.3) !important; }"));
    }

    @Test public void highlightsAndTheFirstChosenWordAreTintedWithTheAccent() {
        String css = ReaderCss.of(ReaderSettings.DEFAULT, 0, 0, 0xFFAF52DE);
        assertTrue(css.contains("span.sumi-hl { background-color: rgba(175, 82, 222, 0.2) !important; }"));
        assertTrue(css.contains("span.sumi-pick { background-color: rgba(175, 82, 222, 0.5) !important; }"));
    }
    @Test public void theBookmarkOfAPlaceIsFoundByItsPosition() {
        java.util.List<Bookmark> marks = new java.util.ArrayList<>();
        marks.add(new Bookmark(new BookPosition(1, 0.25), "a"));
        marks.add(new Bookmark(new BookPosition(3, 0.5), "b"));
        org.junit.Assert.assertEquals(1, Bookmarks.indexAt(marks, new BookPosition(3, 0.5)));
        org.junit.Assert.assertEquals(0, Bookmarks.indexAt(marks, new BookPosition(1, 0.25)));
        org.junit.Assert.assertEquals(-1, Bookmarks.indexAt(marks, new BookPosition(3, 0.6)));
        org.junit.Assert.assertEquals(-1, Bookmarks.indexAt(new java.util.ArrayList<>(), new BookPosition(0, 0)));
    }
}
