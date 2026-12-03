package ch.dumbphone.core.reader;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** KOReader's notes next to a book (metadata.epub.lua): only how far the book was read is kept. */
public final class KoreaderSidecar {
    private static final Pattern PERCENT = Pattern.compile("\\[\"percent_finished\"\\]\\s*=\\s*([0-9.]+)");

    private KoreaderSidecar() {}

    /** From 0 to 1, or -1 when the file does not say. */
    public static double percentFinished(String lua) {
        Matcher m = PERCENT.matcher(lua == null ? "" : lua);
        return m.find() ? Double.parseDouble(m.group(1)) : -1;
    }
}
