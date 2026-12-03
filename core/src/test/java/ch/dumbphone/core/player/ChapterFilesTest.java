package ch.dumbphone.core.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ChapterFilesTest {
    @Test public void audioExtensionsInAnyCase() {
        assertTrue(ChapterFiles.isAudio("a.mp3"));
        assertTrue(ChapterFiles.isAudio("a.M4A"));
        assertTrue(ChapterFiles.isAudio("a.ogg"));
        assertFalse(ChapterFiles.isAudio("cover.jpg"));
    }

    @Test public void metadataRoundTrip() {
        Chapter c = ChapterFiles.decode("f.mp3", ChapterFiles.encode("61000", "Chapitre I | début"));
        assertEquals("f.mp3", c.fileName);
        assertEquals(61_000, c.durationMs);
        assertEquals("Chapitre I | début", c.title);
    }

    @Test public void missingMetadataMeansNoLengthAndNoTitle() {
        Chapter c = ChapterFiles.decode("f.mp3", ChapterFiles.encode(null, null));
        assertEquals(0, c.durationMs);
        assertEquals("", c.title);
    }

    @Test public void unreadableFileIsStoredAsEmpty() {
        assertEquals(ChapterFiles.encode(null, null), ChapterFiles.UNREADABLE);
    }
}
