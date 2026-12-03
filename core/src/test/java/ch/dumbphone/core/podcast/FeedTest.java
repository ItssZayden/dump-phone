package ch.dumbphone.core.podcast;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.Test;

public class FeedTest {
    private static final String RSS = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
            + "<rss version=\"2.0\" xmlns:itunes=\"http://www.itunes.com/dtds/podcast-1.0.dtd\"><channel>"
            + "<title>Le code a changé</title>"
            + "<item><title>Épisode 2 : l'IA</title><guid>id-2</guid>"
            + "<pubDate>Fri, 06 Nov 2026 06:42:00 +0100</pubDate>"
            + "<enclosure url=\"https://media.example.org/ep2.mp3?x=1\" type=\"audio/mpeg\" length=\"1\"/>"
            + "<itunes:duration>01:02:03</itunes:duration></item>"
            + "<item><title>Épisode 1</title>"
            + "<pubDate>Fri, 30 Oct 2026 06:42:00 +0100</pubDate>"
            + "<enclosure url=\"https://media.example.org/ep1.m4a\" type=\"audio/x-m4a\"/>"
            + "<itunes:duration>754</itunes:duration></item>"
            + "<item><title>Texte seulement, sans audio</title></item>"
            + "</channel></rss>";

    private static Feed parse(String xml) throws IOException {
        return Feed.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test public void readsTheShowTitle() throws IOException {
        assertEquals("Le code a changé", parse(RSS).title);
    }

    @Test public void theLogoTitleIsNotTheShowTitle() throws IOException {
        Feed feed = parse("<rss><channel><image><title>Logo</title></image><title>Vrai titre</title>"
                + "<item><title>A</title><enclosure url=\"https://x/a.mp3\"/></item></channel></rss>");
        assertEquals("Vrai titre", feed.title);
        assertEquals("A", feed.items.get(0).title);
    }

    @Test public void keepsOnlyItemsWithAudio() throws IOException {
        assertEquals(2, parse(RSS).items.size());
    }

    @Test public void readsTitleAudioAndDate() throws IOException {
        FeedItem first = parse(RSS).items.get(0);
        assertEquals("Épisode 2 : l'IA", first.title);
        assertEquals("https://media.example.org/ep2.mp3?x=1", first.url);
        assertEquals(1_793_943_720_000L, first.published);
    }

    @Test public void durationAsClockOrSeconds() throws IOException {
        Feed feed = parse(RSS);
        assertEquals(3_723_000, feed.items.get(0).durationMs);
        assertEquals(754_000, feed.items.get(1).durationMs);
    }

    @Test public void durationAsMinutesAndSeconds() {
        assertEquals(125_000, FeedItem.parseDuration("2:05"));
    }

    @Test public void missingOrOddValuesAreZero() {
        assertEquals(0, FeedItem.parseDuration(null));
        assertEquals(0, FeedItem.parseDuration("longue"));
        assertEquals(0, FeedItem.parseDate(null));
        assertEquals(0, FeedItem.parseDate("hier"));
    }

    @Test public void unreadableFeedIsAnError() {
        try {
            parse("<html>pas un flux");
            org.junit.Assert.fail();
        } catch (IOException expected) {
            assertEquals(true, expected.getMessage().startsWith("Flux illisible"));
        }
    }

    @Test public void theShowTitleIsTheTitleEvenAfterOtherFields() throws IOException {
        Feed feed = parse("<rss><channel><link>https://site</link><title>Titre</title></channel></rss>");
        assertEquals("Titre", feed.title);
    }

    @Test public void aFeedWithoutTitleHasNone() throws IOException {
        assertNull(parse("<rss><channel><link>https://site</link></channel></rss>").title);
    }

    @Test public void strayTextDoesNotLeakIntoTheNextField() throws IOException {
        Feed feed = parse("<rss><channel><item><guid>g</guid>x<title>A</title><enclosure url=\"https://x/a.mp3\"/></item>"
                + "</channel></rss>");
        assertEquals("A", feed.items.get(0).title);
    }
}
