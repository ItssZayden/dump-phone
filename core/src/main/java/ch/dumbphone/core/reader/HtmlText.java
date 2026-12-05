package ch.dumbphone.core.reader;

/**
 * How much text a chapter holds: the characters of its body, without tags, an entity counting as one character and
 * a run of spaces as one. Pages follow the text, not the file's size: some files are mostly markup.
 */
public final class HtmlText {
    private HtmlText() {}

    public static long letters(String html) {
        int at = Math.max(0, html.indexOf("<body"));
        long count = 0;
        boolean space = true;
        while (at < html.length()) {
            char c = html.charAt(at);
            at = c == '<' ? past(html, at, '>') : c == '&' ? past(html, at, ';') : at + 1;
            boolean blank = Character.isWhitespace(c);
            count += c == '<' || blank && space ? 0 : 1;
            space = c == '<' ? space : blank;
        }
        return count;
    }

    /** Just after the next {@code end}, or the end of the text. */
    private static int past(String html, int at, char end) {
        int found = html.indexOf(end, at);
        return found < 0 ? html.length() : found + 1;
    }
}
