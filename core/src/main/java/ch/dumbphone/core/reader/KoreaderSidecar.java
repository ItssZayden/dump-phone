package ch.dumbphone.core.reader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * KOReader's notes next to a book (metadata.epub.lua): how far the book was read, and its highlights.
 * A highlight's place is a crengine XPointer; only its chapter, "DocFragment[n]" (n counts the reading
 * order from 1), can be used here: the words themselves are found again by their text.
 */
public final class KoreaderSidecar {
    private static final Pattern PERCENT = Pattern.compile("\\[\"percent_finished\"\\]\\s*=\\s*([0-9.]+)");
    private static final String ANNOTATIONS = "[\"annotations\"] = {";
    /** The annotations table ends where a line closes it at the first level of the file. */
    private static final Pattern TABLE_END = Pattern.compile("\n {4}\\}");
    private static final Pattern ENTRY = Pattern.compile("\\[[0-9]+\\] = \\{");
    private static final Pattern FRAGMENT = Pattern.compile("DocFragment\\[([0-9]+)\\]");
    private static final Pattern ESCAPE = Pattern.compile("\\\\(.)");

    private KoreaderSidecar() {}

    /** From 0 to 1, or -1 when the file does not say. */
    public static double percentFinished(String lua) {
        Matcher m = PERCENT.matcher(lua == null ? "" : lua);
        return m.find() ? Double.parseDouble(m.group(1)) : -1;
    }

    /** The highlights, each the first passage with its words in its chapter; bookmarks are left out. */
    public static List<Highlight> highlights(String lua) {
        int start = lua == null ? -1 : lua.indexOf(ANNOTATIONS);
        if (start < 0) return Collections.emptyList();
        List<Highlight> found = new ArrayList<>();
        for (String entry : ENTRY.split(table(lua, start + ANNOTATIONS.length()))) addEntry(found, entry);
        return found;
    }

    private static String table(String lua, int from) {
        Matcher end = TABLE_END.matcher(lua);
        return end.find(from) ? lua.substring(from, end.start()) : lua.substring(from);
    }

    private static void addEntry(List<Highlight> found, String entry) {
        Matcher fragment = FRAGMENT.matcher(field(entry, "pos0"));
        String text = field(entry, "text");
        if (fragment.find() && !text.isEmpty()) {
            found.add(new Highlight(Integer.parseInt(fragment.group(1)) - 1, 0, text, 0, field(entry, "note")));
        }
    }

    /** A string field of the entry, unescaped; empty when it has none. */
    private static String field(String entry, String name) {
        Matcher m = Pattern.compile("\\[\"" + name + "\"\\] = \"((?:[^\"\\\\]|\\\\.)*)\"").matcher(entry);
        return m.find() ? unescape(m.group(1)) : "";
    }

    private static String unescape(String quoted) {
        Matcher m = ESCAPE.matcher(quoted);
        StringBuffer out = new StringBuffer();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(escaped(m.group(1).charAt(0))));
        m.appendTail(out);
        return out.toString();
    }

    private static String escaped(char c) {
        if (c == 'n') return "\n";
        return c == 't' ? "\t" : String.valueOf(c);
    }
}
