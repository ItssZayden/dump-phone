package ch.dumbphone.core.music;

import ch.dumbphone.core.Sorted;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** The music tab's three views of the same songs: by title, by album, by artist. */
public final class MusicLibrary {
    /** Folders that hold sounds which are not music. */
    private static final String[] NOT_MUSIC = {
        "/Livres audio/", "/Podcasts/", "/Android/data/", "/Notifications/", "/Ringtones/", "/Alarms/"};

    private MusicLibrary() {}

    public static boolean isMusic(String path) {
        for (String folder : NOT_MUSIC) {
            if (path.contains(folder)) return false;
        }
        return true;
    }

    public static List<Track> songs(List<Track> tracks) {
        Collator collator = collator();
        return Sorted.copy(tracks, (a, b) -> collator.compare(a.title, b.title));
    }

    public static List<TrackGroup> albums(List<Track> tracks) {
        List<TrackGroup> albums = new ArrayList<>();
        for (Map.Entry<String, List<Track>> e : group(tracks, true).entrySet()) {
            albums.add(new TrackGroup(e.getKey(), e.getValue().get(0).artist, e.getValue()));
        }
        return albums;
    }

    public static List<TrackGroup> artists(List<Track> tracks) {
        List<TrackGroup> artists = new ArrayList<>();
        for (Map.Entry<String, List<Track>> e : group(tracks, false).entrySet()) {
            artists.add(new TrackGroup(e.getKey(), count(e.getValue().size()), e.getValue()));
        }
        return artists;
    }

    /** The songs of the album or artist named {@code name}; none when it is gone. */
    public static List<Track> tracksOf(List<TrackGroup> groups, String name) {
        for (TrackGroup g : groups) {
            if (g.name.equals(name)) return g.tracks;
        }
        return Collections.emptyList();
    }

    private static String count(int n) {
        return n + (n == 1 ? " titre" : " titres");
    }

    /** Groups by album or artist name, alphabetically; inside, album order then track number. */
    private static Map<String, List<Track>> group(List<Track> tracks, boolean byAlbum) {
        Map<String, List<Track>> groups = new TreeMap<>(collator());
        for (Track t : playingOrder(tracks)) {
            String key = byAlbum ? t.album : t.artist;
            if (!groups.containsKey(key)) groups.put(key, new ArrayList<Track>());
            groups.get(key).add(t);
        }
        return groups;
    }

    private static List<Track> playingOrder(List<Track> tracks) {
        Collator collator = collator();
        return Sorted.copy(tracks, (a, b) -> {
            int byAlbum = collator.compare(a.album, b.album);
            return byAlbum != 0 ? byAlbum : Integer.compare(a.trackNo, b.trackNo);
        });
    }

    private static Collator collator() {
        Collator collator = Collator.getInstance(Locale.FRENCH);
        collator.setStrength(Collator.PRIMARY);
        return collator;
    }
}
