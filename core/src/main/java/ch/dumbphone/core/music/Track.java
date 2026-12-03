package ch.dumbphone.core.music;

/** One song from the phone's media index. Missing tags get readable names. */
public final class Track {
    private static final String UNKNOWN = "<unknown>";

    public final String path;
    public final String title;
    public final String artist;
    public final String album;
    public final int trackNo;
    public final long durationMs;

    public Track(String path, String title, String artist, String album, int trackNo, long durationMs) {
        this.path = path;
        this.title = title;
        this.artist = orDefault(artist, "Artiste inconnu");
        this.album = orDefault(album, "Album inconnu");
        this.trackNo = trackNo;
        this.durationMs = durationMs;
    }

    private static String orDefault(String tag, String fallback) {
        return tag == null || tag.equals(UNKNOWN) ? fallback : tag;
    }

    @Override public String toString() {
        return title;
    }
}
