package ch.dumbphone.core.reader;

import java.util.Locale;
import java.util.Set;

/** The names of a CBZ made from an EPUB of images: the archive's own, and its pages', so they sort in reading order. */
public final class CbzNames {
    private CbzNames() {}

    /** Page {@code index} (from 0) of {@code count}: "001.jpg", with at least three digits and the image's kind. */
    public static String entry(int index, int count, String imagePath) {
        int digits = Math.max(3, String.valueOf(count).length());
        return String.format(Locale.ROOT, "%0" + digits + "d", index + 1) + extension(imagePath);
    }

    private static String extension(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? ".jpg" : name.substring(dot).toLowerCase(Locale.ROOT);
    }

    /** The book's title, without the signs a file name cannot hold. */
    public static String file(String title) {
        String name = title.replaceAll("[\\\\/:*?\"<>|]", " ").replaceAll("\\s+", " ").trim();
        return (name.isEmpty() ? "manga" : name) + ".cbz";
    }

    /** {@code name}, or "name (2).cbz" and so on when a file of that name is already there. */
    public static String free(String name, Set<String> taken) {
        String base = name.substring(0, name.length() - ".cbz".length());
        String free = name;
        for (int n = 2; taken.contains(free); n++) free = base + " (" + n + ").cbz";
        return free;
    }
}
