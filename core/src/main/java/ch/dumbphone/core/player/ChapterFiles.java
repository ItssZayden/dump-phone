package ch.dumbphone.core.player;

import java.util.Locale;

/** Which files are chapters, and how a chapter's length and title are cached as one string. */
public final class ChapterFiles {
    private static final String SEPARATOR = "|";
    /** What is cached for a file the system could not read. */
    public static final String UNREADABLE = "0" + SEPARATOR;

    private ChapterFiles() {}

    public static boolean isAudio(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".ogg");
    }

    /** Either value may be null when the file does not carry it. */
    public static String encode(String durationMs, String title) {
        return (durationMs == null ? "0" : durationMs) + SEPARATOR + (title == null ? "" : title);
    }

    public static Chapter decode(String fileName, String cached) {
        int cut = cached.indexOf(SEPARATOR);
        return new Chapter(fileName, cached.substring(cut + 1), Long.parseLong(cached.substring(0, cut)));
    }
}
