package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class MangaLookTest {
    private static final int W = 0xffffffff;
    private static final int K = 0xff000000;

    @Test public void byDefaultNothingChangesThePage() {
        MangaLook look = MangaLook.decode(null);
        assertFalse(look.crop);
        assertFalse(look.night);
        assertFalse(look.skipBlank);
        assertFalse(look.keepZoom);
        assertEquals("0000", look.encode());
    }

    @Test public void eachChoiceIsKeptAndReadBack() {
        MangaLook look = MangaLook.decode("1010");
        assertTrue(look.crop);
        assertFalse(look.night);
        assertTrue(look.skipBlank);
        assertFalse(look.keepZoom);
        assertEquals("1010", look.encode());
        assertEquals("0000", MangaLook.decode("abc").encode());
        assertEquals("0000", MangaLook.decode("10").encode());
    }

    @Test public void aToggleChangesOnlyItsChoice() {
        MangaLook look = MangaLook.decode("0000");
        assertEquals("1000", look.toggled(0).encode());
        assertEquals("0100", look.toggled(1).encode());
        assertEquals("0010", look.toggled(2).encode());
        assertEquals("0001", look.toggled(3).encode());
        assertEquals("0111", MangaLook.decode("1111").toggled(0).encode());
    }

    @Test public void theMenuSaysWhatIsOn() {
        assertEquals(Arrays.asList("Recadrer les marges : oui", "Mode nuit : non", "Sauter les pages blanches : non",
                "Garder le zoom : oui"), Arrays.asList(MangaLook.decode("1001").labels()));
    }

    @Test public void aPageWithoutInkIsBlank() {
        int[] white = new int[400 * 600];
        Arrays.fill(white, W);
        assertTrue(PageCrop.blank(white, 400, 600));
        white[1234] = K; // a speck of dust
        assertTrue(PageCrop.blank(white, 400, 600));
    }

    @Test public void aPageWithALineOfInkIsNotBlank() {
        int[] page = new int[400 * 600];
        Arrays.fill(page, W);
        for (int x = 100; x < 300; x++) page[300 * 400 + x] = K;
        assertFalse(PageCrop.blank(page, 400, 600));
    }

    private static int[] white(int w, int h) {
        int[] page = new int[w * h];
        Arrays.fill(page, W);
        return page;
    }

    @Test public void aRowNeedsThreeDarkPixelsOnAPageFourHundredWide() {
        int[] page = white(400, 600);
        page[300 * 400 + 10] = K;
        page[300 * 400 + 50] = K;
        assertTrue(PageCrop.blank(page, 400, 600));
        page[300 * 400 + 90] = K;
        assertFalse(PageCrop.blank(page, 400, 600));
    }

    @Test public void aColumnNeedsFourDarkPixelsOnAPageSixHundredHigh() {
        int[] page = white(400, 600);
        for (int y = 0; y < 3; y++) page[y * 400] = K;
        assertTrue(PageCrop.blank(page, 400, 600));
        page[3 * 400] = K;
        assertFalse(PageCrop.blank(page, 400, 600));
    }

    @Test public void aSmallWhitePageIsBlankAndOneDotIsInkOnIt() {
        int[] page = white(10, 10);
        assertTrue(PageCrop.blank(page, 10, 10));
        page[55] = K;
        assertFalse(PageCrop.blank(page, 10, 10));
    }

    @Test public void aMangaFileIsFiledUnderItsSeries() {
        assertEquals("Black Clover", MangaSeries.of("Black Clover T01, episode 1"));
        assertEquals("Dr. Stone", MangaSeries.of("Dr. Stone - Tome 01 Stone World"));
        assertEquals("Haikyu!! Les AS du Volley", MangaSeries.of("Haikyu!! Les AS du Volley, Tome 1 Chapitre 1"));
        assertEquals("Jujutsu Kaisen", MangaSeries.of("Jujutsu Kaisen 0"));
        assertEquals("Kaiju n°8", MangaSeries.of("Kaiju n°8 T01, episode 1"));
        assertEquals("Kuroko's Basket", MangaSeries.of("Kuroko's Basket, Tome 1 Extrait gratuit"));
        assertEquals("The Promised Neverland", MangaSeries.of("The Promised Neverland Tome 1, episode 1"));
        assertEquals("World Trigger", MangaSeries.of("World Trigger, Tome 1, episode 1"));
        assertEquals("One Piece", MangaSeries.of("One Piece Vol. 3"));
        assertEquals("Naruto", MangaSeries.of("Naruto - Chapitre 12"));
    }

    @Test public void aNameWithoutVolumeIsItsOwnSeries() {
        assertEquals("Exemple SumiFlow", MangaSeries.of("Exemple SumiFlow"));
        assertEquals("Kaiju n°8", MangaSeries.of("Kaiju n°8"));
        assertEquals("20th Century Boys", MangaSeries.of("20th Century Boys"));
        assertEquals("T01", MangaSeries.of("T01"));
    }

    @Test public void comicInfoKeepsTitleSeriesAndAuthor() {
        String xml = ComicInfo.xml("Kuroko's Basket, Tome 1", "Kuroko's Basket", "Tadatoshi Fujimaki & co <1>");
        assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<ComicInfo"));
        assertTrue(xml.contains("<Series>Kuroko's Basket</Series>"));
        assertTrue(xml.contains("<Writer>Tadatoshi Fujimaki &amp; co &lt;1&gt;</Writer>"));
        assertEquals("Tadatoshi Fujimaki & co <1>", ComicInfo.writer(xml));
        assertEquals("", ComicInfo.writer("<ComicInfo><Title>x</Title></ComicInfo>"));
        assertEquals("", ComicInfo.writer(null));
    }
}
