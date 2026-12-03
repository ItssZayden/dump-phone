package ch.dumbphone.core.reader;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The type the browser engine needs for each file of a book, from its extension. */
public final class ReaderMime {
    private static final Map<String, String> TYPES = new HashMap<>();

    static {
        TYPES.put("xhtml", "application/xhtml+xml");
        TYPES.put("xht", "application/xhtml+xml");
        TYPES.put("html", "text/html");
        TYPES.put("htm", "text/html");
        TYPES.put("css", "text/css");
        TYPES.put("jpg", "image/jpeg");
        TYPES.put("jpeg", "image/jpeg");
        TYPES.put("png", "image/png");
        TYPES.put("gif", "image/gif");
        TYPES.put("svg", "image/svg+xml");
        TYPES.put("ttf", "font/ttf");
        TYPES.put("otf", "font/otf");
    }

    private ReaderMime() {}

    public static String of(String path) {
        String type = TYPES.get(extension(path));
        return type == null ? "application/octet-stream" : type;
    }

    /** Chapters get SumiFlow's style and page script. */
    public static boolean isPage(String path) {
        return of(path).contains("html");
    }

    private static String extension(String path) {
        return path.substring(path.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
