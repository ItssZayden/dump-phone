package ch.dumbphone.core.reader;

/** Pages of a chapter as laid out on screen; they change with the font, the share read does not. */
public final class Pages {
    private Pages() {}

    /** The page holding {@code fraction} of a chapter laid out on {@code pages} pages. */
    public static int of(double fraction, int pages) {
        return Math.max(0, Math.min(pages - 1, (int) Math.floor(fraction * pages + 1e-6)));
    }

    public static double fraction(int page, int pages) {
        return pages <= 0 ? 0 : page / (double) pages;
    }
}
