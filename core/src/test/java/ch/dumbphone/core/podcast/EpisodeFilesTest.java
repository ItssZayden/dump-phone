package ch.dumbphone.core.podcast;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EpisodeFilesTest {
    @Test public void forbiddenCharactersAreRemoved() {
        assertEquals("Episode 2 l'IA", EpisodeFiles.safe("Episode 2 : l'IA?"));
    }

    @Test public void spacesAreCollapsedAndTrimmed() {
        assertEquals("a b", EpisodeFiles.safe("  a   /  b "));
    }

    @Test public void accentsAreKept() {
        assertEquals("Le code a changé", EpisodeFiles.safe("Le code a changé"));
    }

    @Test public void longNamesAreCut() {
        assertEquals(EpisodeFiles.MAX_NAME, EpisodeFiles.safe(new String(new char[200]).replace('\0', 'x')).length());
    }

    @Test public void emptyNameGetsAPlaceholder() {
        assertEquals("Sans titre", EpisodeFiles.safe(" ?? "));
    }

    @Test public void episodeKeepsTheAudioExtensionOfItsLink() {
        assertEquals("Ep 1.m4a", EpisodeFiles.fileName("Ep 1", "https://cdn.fr/a/b.M4A?token=1"));
        assertEquals("Ep 1.mp3", EpisodeFiles.fileName("Ep 1", "https://cdn.fr/stream?id=4"));
        assertEquals("Ep 1.ogg", EpisodeFiles.fileName("Ep 1", "https://cdn.fr/x.ogg#t"));
    }

    @Test public void partialDownloadsHaveTheirOwnSuffix() {
        assertEquals("Ep 1.m4a.part", EpisodeFiles.partial("Ep 1.m4a"));
    }
}
