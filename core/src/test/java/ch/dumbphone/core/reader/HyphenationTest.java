package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

public class HyphenationTest {
    private static final String SAMPLE = "<HyphenationDescription>\n"
            + "<pattern>1ba</pattern><pattern>1ca</pattern><pattern>1da</pattern>\n"
            + "<pattern> ab4</pattern><pattern>a1</pattern><pattern>2a </pattern>\n"
            + "</HyphenationDescription>";

    private static Hyphenator french() throws IOException {
        byte[] file = Files.readAllBytes(Paths.get("../sumiflow/src/main/assets/sumiflow/hyph/French.pattern"));
        return Hyphenator.parse(new String(file, StandardCharsets.UTF_8), 2, 3);
    }

    @Test public void oddValuesBetweenLettersAreBreaks() {
        Hyphenator h = Hyphenator.parse(SAMPLE, 1, 1);
        assertEquals("ca-da-ba", h.hyphenate("cadaba", "-"));
    }

    @Test public void evenValuesForbidAndTheHighestValueWins() {
        Hyphenator h = Hyphenator.parse(SAMPLE, 1, 1);
        // "a1" allows a break after the first a; " ab4" beats "1ca" after a leading "ab"; "2a " keeps a final a.
        assertEquals("a-bca", h.hyphenate("abca", "-"));
    }

    @Test public void breaksStayClearOfBothEnds() {
        Hyphenator h = Hyphenator.parse(SAMPLE, 3, 3);
        assertEquals("cada-baca", h.hyphenate("cadabaca", "-"));
        assertEquals("cada", h.hyphenate("cada", "-"));
    }

    @Test public void capitalsAreHyphenatedLikeSmallLetters() {
        Hyphenator h = Hyphenator.parse(SAMPLE, 1, 1);
        assertEquals("Ca-Da-ba", h.hyphenate("CaDaba", "-"));
    }

    @Test public void frenchWordsBreakBetweenSyllables() throws IOException {
        Hyphenator h = french();
        assertEquals("cho-co-lat", h.hyphenate("chocolat", "-"));
        assertEquals("mai-son", h.hyphenate("maison", "-"));
        assertEquals("ex-tra-or-di-naire", h.hyphenate("extraordinaire", "-"));
        assertEquals("ap-par-te-ment", h.hyphenate("appartement", "-"));
        assertEquals("Hol-mes", h.hyphenate("Holmes", "-"));
    }

    @Test public void onlyTheTextOfAPageGetsSoftHyphens() {
        Hyphenator h = Hyphenator.parse(SAMPLE, 1, 1);
        String html = "<html><head><title>cadaba</title><style>p.cadaba{}</style></head>"
                + "<body><p class=\"cadaba\">cadaba ca, cadaba&amp;cadaba</p><!-- cadaba > x --></body></html>";
        String soft = HtmlHyphenation.soften(html, h, 5);
        assertEquals("<html><head><title>ca­da­ba</title><style>p.cadaba{}</style></head>"
                + "<body><p class=\"cadaba\">ca­da­ba ca, ca­da­ba&amp;ca­da­ba</p>"
                + "<!-- cadaba > x --></body></html>", soft);
    }

    @Test public void scriptsAreLeftAlone() {
        Hyphenator h = Hyphenator.parse(SAMPLE, 1, 1);
        assertEquals("<SCRIPT>var cadaba;</SCRIPT>", HtmlHyphenation.soften("<SCRIPT>var cadaba;</SCRIPT>", h, 5));
    }

    @Test public void onlyFrenchBooksAreHyphenated() {
        assertEquals(true, HtmlHyphenation.isFrench("fr"));
        assertEquals(true, HtmlHyphenation.isFrench("fr-CH"));
        assertEquals(true, HtmlHyphenation.isFrench("FR"));
        assertEquals(false, HtmlHyphenation.isFrench("en"));
        assertEquals(false, HtmlHyphenation.isFrench(""));
    }
}
