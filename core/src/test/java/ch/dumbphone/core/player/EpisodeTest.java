package ch.dumbphone.core.player;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class EpisodeTest {
    private static Episode episode(String file, String tagTitle, long modified) {
        return new Episode("Le code a change", "/media/Le code a change/" + file, file, tagTitle, 60_000, modified);
    }

    @Test public void episodeIsAOneChapterBookNamedAfterItsShow() {
        Audiobook book = episode("ep1.m4a", "Le dilemme", 5).asAudiobook();
        assertEquals("Le code a change", book.author);
        assertEquals("Le dilemme", book.name);
        assertEquals(1, book.chapters().size());
        assertEquals("/media/Le code a change/ep1.m4a", book.chapters().get(0).fileName);
        assertEquals(60_000, book.totalMs());
    }

    @Test public void untaggedEpisodeIsNamedAfterItsFile() {
        assertEquals("ep1", episode("ep1.m4a", "", 5).asAudiobook().name);
    }

    @Test public void aOneLetterFileNameLosesOnlyItsExtension() {
        assertEquals("a", episode("a.mp3", "", 5).asAudiobook().name);
    }

    @Test public void aFileNameStartingWithADotIsKeptWhole() {
        assertEquals(".m4a", episode(".m4a", "", 5).asAudiobook().name);
    }

    @Test public void eachEpisodeHasItsOwnPlace() {
        assertEquals("podcast:Le code a change/ep1.m4a", episode("ep1.m4a", "", 5).asAudiobook().title);
    }

    @Test public void newestEpisodesComeFirst() {
        Episode old = episode("a.m4a", "", 1), recent = episode("b.m4a", "", 9), middle = episode("c.m4a", "", 5);
        List<Episode> sorted = Episodes.newestFirst(Arrays.asList(old, recent, middle));
        assertEquals(Arrays.asList(recent, middle, old), sorted);
    }
}
