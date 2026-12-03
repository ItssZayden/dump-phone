package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class QuoteMarkupTest {
    private static void assertSpan(QuoteMarkup.Span span, int start, int end, QuoteMarkup.Style style) {
        assertEquals(start, span.start);
        assertEquals(end, span.end);
        assertEquals(style, span.style);
    }

    @Test public void starsMarkAccentedWordsAndDisappear() {
        QuoteMarkup m = QuoteMarkup.parse("Try alone,\n*WIN ALONE.*");
        assertEquals("Try alone,\nWIN ALONE.", m.text);
        assertSpan(m.spans.get(0), 11, 21, QuoteMarkup.Style.ACCENT);
    }

    @Test public void doubleStarsMakeBold() {
        QuoteMarkup m = QuoteMarkup.parse("**Try** alone");
        assertEquals("Try alone", m.text);
        assertSpan(m.spans.get(0), 0, 3, QuoteMarkup.Style.BOLD);
    }

    @Test public void underscoresMakeItalic() {
        QuoteMarkup m = QuoteMarkup.parse("fail _alone_");
        assertEquals("fail alone", m.text);
        assertSpan(m.spans.get(0), 5, 10, QuoteMarkup.Style.ITALIC);
    }

    @Test public void stylesMixInOneQuote() {
        QuoteMarkup m = QuoteMarkup.parse("**a** _b_ *c*");
        assertEquals("a b c", m.text);
        assertEquals(3, m.spans.size());
        assertSpan(m.spans.get(0), 0, 1, QuoteMarkup.Style.BOLD);
        assertSpan(m.spans.get(1), 2, 3, QuoteMarkup.Style.ITALIC);
        assertSpan(m.spans.get(2), 4, 5, QuoteMarkup.Style.ACCENT);
    }

    @Test public void threeStarsMakeBoldAndAccent() {
        QuoteMarkup m = QuoteMarkup.parse("Try alone, ***WIN***.");
        assertEquals("Try alone, WIN.", m.text);
        assertEquals(2, m.spans.size());
        assertSpan(m.spans.get(0), 11, 14, QuoteMarkup.Style.BOLD);
        assertSpan(m.spans.get(1), 11, 14, QuoteMarkup.Style.ACCENT);
    }

    @Test public void markersNestToCombineStyles() {
        QuoteMarkup m = QuoteMarkup.parse("**_seul_**");
        assertEquals("seul", m.text);
        assertSpan(m.spans.get(0), 0, 4, QuoteMarkup.Style.BOLD);
        assertSpan(m.spans.get(1), 0, 4, QuoteMarkup.Style.ITALIC);
    }

    @Test public void aStyleCanColourPartOfAnother() {
        QuoteMarkup m = QuoteMarkup.parse("_win *alone*_");
        assertEquals("win alone", m.text);
        assertSpan(m.spans.get(0), 0, 9, QuoteMarkup.Style.ITALIC);
        assertSpan(m.spans.get(1), 4, 9, QuoteMarkup.Style.ACCENT);
    }

    @Test public void nestedPartsKeepTheirPlaceInTheWholeQuote() {
        QuoteMarkup m = QuoteMarkup.parse("Try, **fail _alone_**");
        assertEquals("Try, fail alone", m.text);
        assertSpan(m.spans.get(0), 5, 15, QuoteMarkup.Style.BOLD);
        assertSpan(m.spans.get(1), 10, 15, QuoteMarkup.Style.ITALIC);
    }

    @Test public void aLoneMarkerStaysAsWritten() {
        assertEquals("5 * 3 = 15", QuoteMarkup.parse("5 * 3 = 15").text);
        assertEquals("fichier_nom", QuoteMarkup.parse("fichier_nom").text);
        assertEquals("a ** b", QuoteMarkup.parse("a ** b").text);
        assertEquals(0, QuoteMarkup.parse("a ** b").spans.size());
    }

    @Test public void emptyMarkersAddNothing() {
        QuoteMarkup m = QuoteMarkup.parse("a __ b");
        assertEquals("a  b", m.text);
        assertEquals(0, m.spans.size());
    }

    @Test public void plainTextHasNoStyle() {
        QuoteMarkup m = QuoteMarkup.parse("Que sais-je ?");
        assertEquals("Que sais-je ?", m.text);
        assertEquals(0, m.spans.size());
    }
}
