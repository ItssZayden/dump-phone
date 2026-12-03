package ch.dumbphone.core.music;

import java.util.Collections;
import java.util.List;

/** An album or an artist: a name, one line of detail, and its tracks in playing order. */
public final class TrackGroup {
    public final String name;
    public final String detail;
    public final List<Track> tracks;

    TrackGroup(String name, String detail, List<Track> tracks) {
        this.name = name;
        this.detail = detail;
        this.tracks = Collections.unmodifiableList(tracks);
    }
}
