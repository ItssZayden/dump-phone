package ch.dumbphone.core.music;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.Test;

public class MusicTest {
    private static final Track ZEBRA = new Track("/m/z.mp3", "Zèbre", "Alain", "Jardin", 2, 1000);
    private static final Track ETE = new Track("/m/e.mp3", "été", "Alain", "Jardin", 1, 1000);
    private static final Track AUBE = new Track("/m/a.mp3", "Aube", "Béa", "Ciel", 1, 1000);
    private static final List<Track> ALL = Arrays.asList(ZEBRA, ETE, AUBE);

    // --- library

    @Test public void songsAreAlphabeticalIgnoringAccentsAndCase() {
        assertEquals(Arrays.asList(AUBE, ETE, ZEBRA), MusicLibrary.songs(ALL));
    }

    @Test public void albumsGroupTracksInTrackOrder() {
        List<TrackGroup> albums = MusicLibrary.albums(ALL);
        assertEquals("Ciel", albums.get(0).name);
        assertEquals("Béa", albums.get(0).detail);
        assertEquals("Jardin", albums.get(1).name);
        assertEquals(Arrays.asList(ETE, ZEBRA), albums.get(1).tracks);
    }

    @Test public void artistsGroupTheirTracksByAlbumThenTrack() {
        List<TrackGroup> artists = MusicLibrary.artists(ALL);
        assertEquals("Alain", artists.get(0).name);
        assertEquals(Arrays.asList(ETE, ZEBRA), artists.get(0).tracks);
        assertEquals("2 titres", artists.get(0).detail);
        assertEquals("1 titre", artists.get(1).detail);
    }

    @Test public void aGroupIsFoundByItsName() {
        assertEquals(Arrays.asList(AUBE), MusicLibrary.tracksOf(MusicLibrary.albums(ALL), "Ciel"));
        assertEquals(0, MusicLibrary.tracksOf(MusicLibrary.albums(ALL), "Absent").size());
    }

    @Test public void booksPodcastsAndAppDataAreNotMusic() {
        assertTrue(MusicLibrary.isMusic("/storage/sdcard0/Music/Sons/Pluie.mp3"));
        assertFalse(MusicLibrary.isMusic("/storage/sdcard0/Music/Livres audio/Candide/01.mp3"));
        assertFalse(MusicLibrary.isMusic("/storage/sdcard0/Podcasts/CQFD/ep.mp3"));
        assertFalse(MusicLibrary.isMusic("/storage/sdcard0/Android/data/x/files/a.m4a"));
        assertFalse(MusicLibrary.isMusic("/storage/sdcard0/Notifications/ding.ogg"));
    }

    @Test public void unknownTagsGetReadableNames() {
        Track t = new Track("/m/x.mp3", "x", "<unknown>", null, 0, 0);
        assertEquals("Artiste inconnu", t.artist);
        assertEquals("Album inconnu", t.album);
    }

    // --- queue

    @Test public void shuffleStartsWithTheChosenTrackAndKeepsEveryTrackOnce() {
        int[] order = Queue.shuffled(6, 3, new Random(7));
        assertEquals(3, order[0]);
        Set<Integer> seen = new HashSet<>();
        for (int i : order) seen.add(i);
        assertEquals(6, seen.size());
    }

    @Test public void inOrderIsJustTheIndexes() {
        assertArrayEquals(new int[] {0, 1, 2}, Queue.inOrder(3));
    }

    @Test public void repeatOffStopsAfterTheLastTrack() {
        assertEquals(1, Repeat.OFF.after(0, 2));
        assertEquals(-1, Repeat.OFF.after(1, 2));
    }

    @Test public void repeatAllLoopsBackToTheFirst() {
        assertEquals(0, Repeat.ALL.after(1, 2));
    }

    @Test public void repeatOneStaysOnTheTrack() {
        assertEquals(1, Repeat.ONE.after(1, 2));
    }

    @Test public void repeatCyclesThroughItsModes() {
        assertEquals(Repeat.ALL, Repeat.OFF.next());
        assertEquals(Repeat.ONE, Repeat.ALL.next());
        assertEquals(Repeat.OFF, Repeat.ONE.next());
        assertEquals("Répéter : un", Repeat.ONE.label);
    }

    @Test public void previousRestartsTheTrackAfterThreeSeconds() {
        assertEquals(4, Queue.previous(4, 3_001));
        assertEquals(3, Queue.previous(4, 3_000));
        assertEquals(0, Queue.previous(0, 500));
    }

    @Test public void skippingForwardFromTheLastTrackWrapsAround() {
        assertEquals(0, Queue.next(2, 3));
        assertEquals(2, Queue.next(1, 3));
    }
}
