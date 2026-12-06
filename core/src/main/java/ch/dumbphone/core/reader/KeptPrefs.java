package ch.dumbphone.core.reader;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * An app's settings as text, to keep a copy on the SD card: a new install (after a change of computer, the
 * app must be removed first) finds them there. One line per value, sorted by name: its kind (s text, i int,
 * l long, f float, b yes or no, e a set of texts), its name and its value, tab-separated; tabs, line ends and
 * backslashes inside are written \t, \n, \r and \\. A set's texts are sorted, each written so and ended by a line
 * end, and the whole is written so again.
 */
public final class KeptPrefs {
    private static final String KINDS = "silfbe";

    private KeptPrefs() {}

    /** Values of other kinds are left out. */
    public static String format(Map<String, ?> all) {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, ?> entry : new TreeMap<String, Object>(all).entrySet()) {
            char kind = kind(entry.getValue());
            if (kind == 0) continue;
            text.append(kind).append('\t').append(escaped(entry.getKey())).append('\t')
                    .append(escaped(text(entry.getValue()))).append('\n');
        }
        return text.toString();
    }

    private static char kind(Object value) {
        if (value instanceof String) return 's';
        if (value instanceof Integer) return 'i';
        if (value instanceof Long) return 'l';
        if (value instanceof Float) return 'f';
        if (value instanceof Boolean) return 'b';
        return isTexts(value) ? 'e' : 0;
    }

    private static boolean isTexts(Object value) {
        if (!(value instanceof Set)) return false;
        for (Object item : (Set<?>) value) {
            if (!(item instanceof String)) return false;
        }
        return true;
    }

    private static String text(Object value) {
        if (!(value instanceof Set)) return String.valueOf(value);
        StringBuilder items = new StringBuilder();
        for (Object item : new TreeSet<Object>((Set<?>) value)) items.append(escaped((String) item)).append('\n');
        return items.toString();
    }

    /** Lines that cannot be read are left out. */
    public static Map<String, Object> parse(String text) {
        Map<String, Object> all = new LinkedHashMap<>();
        for (String line : text.split("\n")) {
            String[] parts = line.split("\t", -1);
            if (parts.length != 3 || parts[0].length() != 1 || KINDS.indexOf(parts[0].charAt(0)) < 0) continue;
            try {
                all.put(unescaped(parts[1]), value(parts[0].charAt(0), unescaped(parts[2])));
            } catch (NumberFormatException unreadable) {
                // the line is left out
            }
        }
        return all;
    }

    private static Object value(char kind, String text) {
        switch (kind) {
            case 'i': return Integer.parseInt(text);
            case 'l': return Long.parseLong(text);
            case 'f': return Float.parseFloat(text);
            case 'b': return Boolean.parseBoolean(text);
            case 'e': return texts(text);
            default: return text;
        }
    }

    /** Each text ends with a line end: the part after the last one is nothing. */
    private static Set<String> texts(String text) {
        Set<String> items = new HashSet<>();
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length - 1; i++) items.add(unescaped(lines[i]));
        return items;
    }

    private static String escaped(String text) {
        return text.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static String unescaped(String text) {
        StringBuilder plain = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) plain.append(control(text.charAt(++i)));
            else plain.append(c);
        }
        return plain.toString();
    }

    /** The character written after a backslash: t, n and r stand for a tab and the line ends. */
    private static char control(char c) {
        if (c == 't') return '\t';
        if (c == 'n') return '\n';
        return c == 'r' ? '\r' : c;
    }
}
