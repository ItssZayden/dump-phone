package ch.dumbphone.core.player;

import java.util.Collections;

/** One downloaded podcast episode, played like a one-chapter book. */
public final class Episode {
    public final String show;
    public final String path;
    public final String fileName;
    public final String tagTitle;
    public final long durationMs;
    public final long modified;

    public Episode(String show, String path, String fileName, String tagTitle, long durationMs, long modified) {
        this.show = show;
        this.path = path;
        this.fileName = fileName;
        this.tagTitle = tagTitle;
        this.durationMs = durationMs;
        this.modified = modified;
    }

    public Audiobook asAudiobook() {
        String name = tagTitle.trim().isEmpty() ? stripExtension(fileName) : tagTitle.trim();
        return Audiobook.named(key(show, fileName), show, name,
                Collections.singletonList(new Chapter(path, name, durationMs)));
    }

    /** Positions and the "listened" mark are stored under this. */
    public static String key(String show, String fileName) {
        return "podcast:" + show + "/" + fileName;
    }

    private static String stripExtension(String file) {
        int dot = file.lastIndexOf('.');
        return dot > 0 ? file.substring(0, dot) : file;
    }
}
