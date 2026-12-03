package ch.dumbphone.core.reader;

import ch.dumbphone.core.Sorted;
import ch.dumbphone.core.player.NaturalOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Which names in an archive are pages, and which names in a series folder are chapters. */
public final class MangaPages {
    private static final String[] IMAGES = {".jpg", ".jpeg", ".png", ".webp", ".gif"};

    private MangaPages() {}

    /** Image files, without macOS leftovers or hidden files, in natural order (2 before 10). */
    public static List<String> images(List<String> names) {
        List<String> pages = new ArrayList<>();
        for (String name : names) {
            if (isImage(name) && !isHidden(name)) pages.add(name);
        }
        return Sorted.copy(pages, NaturalOrder.INSTANCE);
    }

    /** CBZ archives and folders (named with a trailing slash), in natural order, folders shown bare. */
    public static List<String> chapters(List<String> names) {
        List<String> chapters = new ArrayList<>();
        for (String name : names) {
            if (!isHidden(name) && isChapter(name)) chapters.add(stripSlash(name));
        }
        return Sorted.copy(chapters, NaturalOrder.INSTANCE);
    }

    private static boolean isChapter(String name) {
        return name.endsWith("/") || name.toLowerCase(Locale.ROOT).endsWith(".cbz");
    }

    private static String stripSlash(String name) {
        return name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
    }

    private static boolean isImage(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String ext : IMAGES) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    private static boolean isHidden(String name) {
        String base = name.substring(name.lastIndexOf('/', name.length() - 2) + 1);
        return base.startsWith(".") || name.startsWith("__MACOSX/");
    }
}
