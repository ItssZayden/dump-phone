package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class HomeQuoteTest {
    private static final List<Quotes.Quote> DAILY = Arrays.asList(
            new Quotes.Quote("Que sais-je ?", "Montaigne"), new Quotes.Quote("Simplifiez.", "Thoreau"));

    @Test public void nothingStoredShowsTheUsersMotto() {
        Quotes.Quote q = HomeQuote.choose(null, DAILY, 0);
        assertEquals("Try alone,\nfail alone,\nWIN ALONE.", q.text);
        assertEquals("", q.author);
    }

    @Test public void ownQuoteIsShownWithoutAuthor() {
        Quotes.Quote q = HomeQuote.choose("Lis chaque jour.", DAILY, 0);
        assertEquals("Lis chaque jour.", q.text);
        assertEquals("", q.author);
    }

    @Test public void settingsDescribeWhatTheHomeShows() {
        assertEquals(HomeQuote.DEFAULT, HomeQuote.describe(null));
        assertEquals("Citation du jour", HomeQuote.describe(" "));
        assertEquals("Lis.", HomeQuote.describe("Lis."));
    }

    @Test public void editorStartsFromTheUsersWords() {
        assertEquals(HomeQuote.DEFAULT, HomeQuote.editable(null));
        assertEquals("", HomeQuote.editable(""));
        assertEquals("Lis.", HomeQuote.editable("Lis."));
    }

    @Test public void emptyOwnQuoteMeansTheQuoteOfTheDay() {
        assertEquals("Simplifiez.", HomeQuote.choose("", DAILY, 1).text);
        assertEquals("Que sais-je ?", HomeQuote.choose("   ", DAILY, 2).text);
    }
}
