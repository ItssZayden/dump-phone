package ch.dumbphone.core.podcast;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EpisodeStateTest {
    @Test public void aDownloadedEpisodeIsReadyToPlay() {
        assertEquals(EpisodeState.READY, EpisodeState.of(true, false));
        assertEquals("Écouter", EpisodeState.READY.action);
    }

    @Test public void aPendingDownloadWins() {
        assertEquals(EpisodeState.DOWNLOADING, EpisodeState.of(false, true));
        assertEquals(EpisodeState.DOWNLOADING, EpisodeState.of(true, true));
    }

    @Test public void otherwiseItCanBeDownloaded() {
        assertEquals(EpisodeState.REMOTE, EpisodeState.of(false, false));
        assertEquals("Télécharger", EpisodeState.REMOTE.action);
    }
}
