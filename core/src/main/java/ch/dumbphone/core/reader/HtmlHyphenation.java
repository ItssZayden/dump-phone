package ch.dumbphone.core.reader;

import java.util.Locale;

/**
 * Puts soft hyphens into the text of a chapter, so the browser engine can break long words at the end
 * of justified lines. Tags, comments, entities, scripts and style sheets are copied untouched.
 */
public final class HtmlHyphenation {
    private static final String SOFT = "­";

    private HtmlHyphenation() {}

    /** The book's language decides: only French has patterns for now. */
    public static boolean isFrench(String language) {
        return language.toLowerCase(Locale.ROOT).startsWith("fr");
    }

    /** Words of at least {@code minLetters} letters get their breaks. */
    public static String soften(String html, Hyphenator h, int minLetters) {
        StringBuilder out = new StringBuilder(html.length() + html.length() / 8);
        int i = 0;
        while (i < html.length()) i = step(html, i, out, h, minLetters);
        return out.toString();
    }

    /** Copies one tag, comment, entity, word or other character; returns where the next one starts. */
    private static int step(String html, int i, StringBuilder out, Hyphenator h, int minLetters) {
        char c = html.charAt(i);
        int end = c == '<' ? markupEnd(html, i) : c == '&' ? entityEnd(html, i) : wordEnd(html, i);
        out.append(Character.isLetter(c) ? word(html.substring(i, end), h, minLetters) : html.substring(i, end));
        return end;
    }

    private static String word(String word, Hyphenator h, int minLetters) {
        return word.length() >= minLetters ? h.hyphenate(word, SOFT) : word;
    }

    /** A tag, or a comment, or a whole script or style element. */
    private static int markupEnd(String html, int i) {
        if (html.startsWith("<!--", i)) return after(html, "-->", i);
        String lower = html.substring(i, Math.min(html.length(), i + 7)).toLowerCase(Locale.ROOT);
        if (lower.startsWith("<script") || lower.startsWith("<style")) return rawEnd(html, i, lower.startsWith("<script") ? "</script>" : "</style>");
        return after(html, ">", i);
    }

    private static int rawEnd(String html, int i, String closing) {
        int close = html.toLowerCase(Locale.ROOT).indexOf(closing, i);
        return close < 0 ? html.length() : close + closing.length();
    }

    private static int after(String html, String closing, int i) {
        int close = html.indexOf(closing, i + 1);
        return close < 0 ? html.length() : close + closing.length();
    }

    private static int entityEnd(String html, int i) {
        int semicolon = html.indexOf(';', i);
        return semicolon < 0 || semicolon - i > 10 ? i + 1 : semicolon + 1;
    }

    /** A run of letters, or a single other character. */
    private static int wordEnd(String html, int i) {
        int end = i + 1;
        while (end < html.length() && Character.isLetter(html.charAt(end)) && Character.isLetter(html.charAt(i))) end++;
        return end;
    }
}
