package ch.dumbphone.core.podcast;

import java.util.Locale;

/** Names of downloaded episodes and show folders: readable, safe on a FAT SD card, never too long. */
public final class EpisodeFiles {
    public static final int MAX_NAME = 80;
    private static final String[] AUDIO = {".m4a", ".ogg", ".mp3"};

    private EpisodeFiles() {}

    /** Removes characters a FAT file system refuses, and collapses spaces. */
    public static String safe(String name) {
        String clean = name.replaceAll("[\\\\/:*?\"<>|]", " ").replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) return "Sans titre";
        return clean.length() > MAX_NAME ? clean.substring(0, MAX_NAME).trim() : clean;
    }

    /** The episode's title, with the audio extension of its link (mp3 when the link does not say). */
    public static String fileName(String title, String url) {
        return safe(title) + extension(url);
    }

    /** Where a download is written until it is complete. */
    public static String partial(String fileName) {
        return fileName + ".part";
    }

    private static String extension(String url) {
        String path = url.split("[?#]", 2)[0].toLowerCase(Locale.ROOT);
        for (String ext : AUDIO) {
            if (path.endsWith(ext)) return ext;
        }
        return ".mp3";
    }
}
