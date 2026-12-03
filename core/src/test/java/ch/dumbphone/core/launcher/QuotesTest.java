package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.Test;

public class QuotesTest {
    private static List<Quotes.Quote> read(String text) throws IOException {
        return Quotes.read(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test public void eachLineIsAQuoteAndItsAuthor() throws IOException {
        List<Quotes.Quote> quotes = read("Que sais-je ?|Montaigne\nSimplifiez, simplifiez.|Thoreau\n");
        assertEquals(2, quotes.size());
        assertEquals("Que sais-je ?", quotes.get(0).text);
        assertEquals("Thoreau", quotes.get(1).author);
    }

    @Test public void accentsSurvive() throws IOException {
        assertEquals("Sénèque", read("Hâte-toi.|Sénèque").get(0).author);
    }

    @Test public void blankLinesAreSkipped() throws IOException {
        assertEquals(1, read("\nA|B\n\n").size());
    }

    @Test public void lineWithoutAuthorKeepsTheText() throws IOException {
        Quotes.Quote q = read("Seulement du texte").get(0);
        assertEquals("Seulement du texte", q.text);
        assertEquals("", q.author);
    }
}
