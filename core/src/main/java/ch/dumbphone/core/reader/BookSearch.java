package ch.dumbphone.core.reader;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds words in a book the way people type them: case and accents do not matter ("colere" finds "colère"). */
public final class BookSearch {
    private static final int CONTEXT = 25;
    private static final Pattern NUMERIC = Pattern.compile("&#(x?)([0-9a-fA-F]+);");

    private BookSearch() {}

    /** One place where the words were found. */
    public static final class Hit {
        /** Where the words start in the chapter's plain text. */
        public final int offset;
        /** The words with some text around them, cut at word boundaries. */
        public final String snippet;

        Hit(int offset, String snippet) {
            this.offset = offset;
            this.snippet = snippet;
        }
    }

    /** The chapter as readable text: no tags, scripts or styles, entities decoded, spaces collapsed. */
    public static String plainText(String html) {
        String text = html.replaceAll("(?is)<(head|script|style)[^>]*>.*?</\\1>", " ").replaceAll("<[^>]*>", " ");
        text = text.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&apos;", "'");
        return numeric(text).replace("&amp;", "&").replaceAll("\\s+", " ").trim();
    }

    private static String numeric(String text) {
        Matcher m = NUMERIC.matcher(text);
        StringBuffer out = new StringBuffer();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(character(m.group(1), m.group(2))));
        m.appendTail(out);
        return out.toString();
    }

    private static String character(String hex, String digits) {
        return new String(Character.toChars(Integer.parseInt(digits, hex.isEmpty() ? 10 : 16)));
    }

    /** At most {@code max} places, in reading order. */
    public static List<Hit> find(String plain, String query, int max) {
        String needle = fold(query.trim());
        if (needle.isEmpty()) return Collections.emptyList();
        String haystack = fold(plain);
        List<Hit> hits = new ArrayList<>();
        for (int at = haystack.indexOf(needle); at >= 0 && hits.size() < max; at = haystack.indexOf(needle, at + 1)) {
            hits.add(new Hit(at, snippet(plain, at, needle.length())));
        }
        return hits;
    }

    /** Lower case without accents, one character for one, so places found match the original text. */
    public static String fold(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) out.append(Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD).charAt(0));
        return out.toString().toLowerCase(Locale.FRENCH);
    }

    private static String snippet(String plain, int at, int length) {
        int start = wordStart(plain, Math.max(0, at - CONTEXT));
        int end = wordEnd(plain, Math.min(plain.length(), at + length + CONTEXT));
        return (start > 0 ? "…" : "") + plain.substring(start, end).trim() + (end < plain.length() ? "…" : "");
    }

    /** Moves a cut made inside a word to the start of the next word. */
    private static int wordStart(String plain, int start) {
        if (start == 0 || plain.charAt(start - 1) == ' ') return start;
        int space = plain.indexOf(' ', start);
        return space < 0 ? start : space + 1;
    }

    /** Moves a cut made inside a word back to the end of the word before. */
    private static int wordEnd(String plain, int end) {
        if (end == plain.length() || plain.charAt(end) == ' ') return end;
        int space = plain.lastIndexOf(' ', end);
        return space < 0 ? end : space;
    }
}
