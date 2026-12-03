package ch.dumbphone.core.player;

import java.util.List;

/** A file may hold several tracks (a cover video, chapters as text); only the sound is played. */
public final class AudioTracks {
    private AudioTracks() {}

    /** Index of the first track whose type starts with "audio/", or -1 when there is none. */
    public static int first(List<String> mimeTypes) {
        for (int i = 0; i < mimeTypes.size(); i++) {
            if (mimeTypes.get(i).startsWith("audio/")) return i;
        }
        return -1;
    }
}
