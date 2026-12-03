package ch.dumbphone.core.reader;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Liang's hyphenation, as TeX does it: patterns give each gap between letters a value; an odd value
 * allows a break there, an even one forbids it, and the highest value wins. A space in a pattern marks
 * the start or end of the word.
 */
public final class Hyphenator {
    private static final Pattern ENTRY = Pattern.compile("<pattern>([^<]*)</pattern>");

    /** Letters of a pattern, with the value of each gap around them (one more than the letters). */
    private final Map<String, int[]> patterns = new HashMap<>();
    /** Words already split: a book repeats its words, and old phones are slow. */
    private final Map<String, String> known = new HashMap<>();
    private final int left;
    private final int right;
    private int longest;

    private Hyphenator(int left, int right) {
        this.left = left;
        this.right = right;
    }

    /** {@code left} and {@code right}: fewest letters kept before the first break and after the last. */
    public static Hyphenator parse(String file, int left, int right) {
        Hyphenator h = new Hyphenator(left, right);
        Matcher m = ENTRY.matcher(file);
        while (m.find()) h.add(m.group(1).replace(' ', '.'));
        return h;
    }

    private void add(String pattern) {
        StringBuilder letters = new StringBuilder();
        int[] values = new int[pattern.length() + 1];
        for (char c : pattern.toCharArray()) read(c, letters, values);
        patterns.put(letters.toString(), java.util.Arrays.copyOf(values, letters.length() + 1));
        longest = Math.max(longest, letters.length());
    }

    private static void read(char c, StringBuilder letters, int[] values) {
        if (Character.isDigit(c)) values[letters.length()] = c - '0'; else letters.append(c);
    }

    /** The word with {@code mark} at each allowed break. */
    public String hyphenate(String word, String mark) {
        String key = mark + word;
        String done = known.get(key);
        if (done != null) return done;
        if (known.size() > 50_000) known.clear();
        done = split(word, mark);
        known.put(key, done);
        return done;
    }

    private String split(String word, String mark) {
        int[] values = values(word.toLowerCase(Locale.FRENCH));
        StringBuilder out = new StringBuilder(word.length() + 4);
        for (int i = 0; i < word.length(); i++) {
            if (i >= left && i <= word.length() - right && values[i + 1] % 2 == 1) out.append(mark);
            out.append(word.charAt(i));
        }
        return out.toString();
    }

    /** values[k] is the gap before character k of ".word." */
    private int[] values(String word) {
        String w = "." + word + ".";
        int[] values = new int[w.length() + 1];
        for (int i = 0; i < w.length(); i++) {
            for (int j = i + 1; j <= Math.min(w.length(), i + longest); j++) apply(patterns.get(w.substring(i, j)), values, i);
        }
        return values;
    }

    private static void apply(int[] pattern, int[] values, int at) {
        if (pattern == null) return;
        for (int k = 0; k < pattern.length; k++) values[at + k] = Math.max(values[at + k], pattern[k]);
    }
}
