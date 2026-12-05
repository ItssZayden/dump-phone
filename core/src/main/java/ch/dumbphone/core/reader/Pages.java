package ch.dumbphone.core.reader;

/** Pages of a chapter as laid out on screen; they change with the font, the share read does not. */
public final class Pages {
    /** Read by the page script, pager.js. */
    static final String CHAR_ANCHOR = "sumi-char-";

    private Pages() {}

    /** The page holding {@code fraction} of a chapter laid out on {@code pages} pages. */
    public static int of(double fraction, int pages) {
        return Math.max(0, Math.min(pages - 1, (int) Math.floor(fraction * pages + 1e-6)));
    }

    public static double fraction(int page, int pages) {
        return pages <= 0 ? 0 : page / (double) pages;
    }

    /**
     * The address anchor that reopens a chapter at a character of its text, from the page script's answer
     * (the character's rank, or -1 or nothing for a page without text): "" when there is no character.
     */
    public static String charAnchor(String rank) {
        return rank != null && rank.matches("[0-9]+") ? CHAR_ANCHOR + rank : "";
    }
}
