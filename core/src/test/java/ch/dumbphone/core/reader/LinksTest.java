package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class LinksTest {
    private static final List<String> SPINE =
            Arrays.asList("OEBPS/Text/ch1.xhtml", "OEBPS/Text/ch2.xhtml", "OEBPS/Text/notes.xhtml");

    // --- where a link leads

    @Test public void aLinkToAnotherFileOfTheBookLeadsToItsChapterAndAnchor() {
        BookLink link = BookLink.of(SPINE, 0, "notes.xhtml#note-3");
        assertEquals(2, link.chapter);
        assertEquals("note-3", link.anchor);
    }

    @Test public void aLinkIsReadFromTheFolderOfTheChapterThatHoldsIt() {
        assertEquals(1, BookLink.of(SPINE, 2, "../Text/ch2.xhtml").chapter);
        assertEquals("", BookLink.of(SPINE, 2, "../Text/ch2.xhtml").anchor);
    }

    @Test public void aLinkMayLeadBackToTheFirstChapter() {
        assertEquals(0, BookLink.of(SPINE, 1, "ch1.xhtml").chapter);
    }

    @Test public void anAnchorAloneStaysInTheSameChapter() {
        BookLink link = BookLink.of(SPINE, 1, "#fn%201");
        assertEquals(1, link.chapter);
        assertEquals("fn 1", link.anchor);
    }

    @Test public void aLinkOutOfTheBookOrToNothingLeadsNowhere() {
        assertNull(BookLink.of(SPINE, 0, "http://example.org/page.html"));
        assertNull(BookLink.of(SPINE, 0, "mailto:a@b.c"));
        assertNull(BookLink.of(SPINE, 0, "missing.xhtml#x"));
        assertNull(BookLink.of(SPINE, 0, ""));
        assertNull(BookLink.of(SPINE, 0, null));
    }

    @Test public void aChapterOutOfTheSpineLeadsNowhereForAnAnchorAlone() {
        assertNull(BookLink.of(SPINE, 3, "#x"));
        assertNull(BookLink.of(SPINE, -1, "#x"));
    }

    // --- which links are notes

    @Test public void aNoteCallIsMarkedSoOrIsAShortNumberOrSign() {
        assertTrue(Footnote.isCall("voir", "noteref"));
        assertTrue(Footnote.isCall("12", ""));
        assertTrue(Footnote.isCall(" [3] ", ""));
        assertTrue(Footnote.isCall("(iv)", ""));
        assertTrue(Footnote.isCall("*", ""));
        assertTrue(Footnote.isCall("a", null));
    }

    @Test public void wordsAreNoNoteCall() {
        assertFalse(Footnote.isCall("Chapitre premier", ""));
        assertFalse(Footnote.isCall("", ""));
        assertFalse(Footnote.isCall("12345", ""));
        assertFalse(Footnote.isCall("voir", "glossterm"));
    }

    @Test public void theNoteTextIsTidiedAndCutWhenVeryLong() {
        assertEquals("1. Une note sur deux lignes.", Footnote.text("  1.\u00a0Une note\n   sur deux li\u00adgnes. "));
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 300; i++) longText.append("mot ");
        String cut = Footnote.text(longText.toString());
        assertEquals(Footnote.MOST + 1, cut.length());
        assertTrue(cut.endsWith("\u2026"));
        assertEquals("", Footnote.text(null));
        assertEquals("Le texte.", Footnote.text(" ↑ Le texte."));
        assertEquals("Le texte.", Footnote.text("^ Le texte."));
        StringBuilder justFits = new StringBuilder();
        for (int i = 0; i < Footnote.MOST; i++) justFits.append('a');
        assertEquals(justFits.toString(), Footnote.text(justFits.toString()));
    }

    @Test public void aNoteOpensOverThePageOnlyForANoteCallWithText() {
        assertEquals("Une note.", Footnote.popup("2", "", " Une\nnote. "));
        assertEquals("", Footnote.popup("2", "", "  "));
        assertEquals("", Footnote.popup("Chapitre II", "", "Le texte du chapitre."));
    }

    // --- the way back

    @Test public void backReturnsThePlacesLeftLastFirst() {
        Trail trail = new Trail();
        assertTrue(trail.isEmpty());
        trail.leave(new BookPosition(0, 0.5));
        trail.leave(new BookPosition(2, 0.1));
        assertFalse(trail.isEmpty());
        assertEquals(2, trail.back().chapter);
        assertEquals(0.5, trail.back().fraction, 1e-9);
        assertNull(trail.back());
        assertTrue(trail.isEmpty());
    }

    @Test public void theSamePlaceLeftTwiceInARowIsKeptOnce() {
        Trail trail = new Trail();
        trail.leave(new BookPosition(1, 0.25));
        trail.leave(new BookPosition(1, 0.25));
        trail.back();
        assertTrue(trail.isEmpty());
    }

    @Test public void onlyTheLastPlacesAreKept() {
        Trail trail = new Trail();
        for (int i = 0; i < Trail.MOST + 5; i++) trail.leave(new BookPosition(i, 0));
        int count = 0;
        BookPosition last = null;
        for (BookPosition at = trail.back(); at != null; at = trail.back()) {
            count++;
            last = at;
        }
        assertEquals(Trail.MOST, count);
        assertEquals(5, last.chapter);
    }
    // --- and forward again, as KOReader's « Avancer vers l'emplacement suivant »

    @Test public void forwardReturnsToThePlaceBackLeftAndBackAgainWorks() {
        Trail trail = new Trail();
        trail.leave(new BookPosition(0, 0.5));
        assertFalse(trail.hasAhead());
        assertEquals(0, trail.back(new BookPosition(4, 0.2)).chapter);
        assertTrue(trail.hasAhead());
        assertTrue(trail.isEmpty());
        BookPosition again = trail.forward(new BookPosition(0, 0.5));
        assertEquals(4, again.chapter);
        assertFalse(trail.hasAhead());
        assertEquals(0.5, trail.back(again).fraction, 1e-9);
        assertEquals(4, trail.forward(new BookPosition(0, 0.5)).chapter);
    }

    @Test public void aNewJumpForgetsTheWayForwardAndNothingToGoBackToLeavesNothingAhead() {
        Trail trail = new Trail();
        assertNull(trail.back(new BookPosition(1, 0)));
        assertFalse(trail.hasAhead());
        assertNull(trail.forward(new BookPosition(1, 0)));
        trail.leave(new BookPosition(0, 0));
        trail.back(new BookPosition(3, 0));
        trail.leave(new BookPosition(0, 0.9));
        assertFalse(trail.hasAhead());
    }
}
