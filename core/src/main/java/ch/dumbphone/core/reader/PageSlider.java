package ch.dumbphone.core.reader;

/** The slider under a manga page: from right to left, its first page is on the right, as the pages turn. */
public final class PageSlider {
    private PageSlider() {}

    /** The slider's place for a page, or the page for a place: the same turn, both ways. */
    public static int mirror(int value, int count, boolean rightToLeft) {
        return rightToLeft ? count - 1 - value : value;
    }

    /** "12 / 63" for the twelfth page. */
    public static String label(int page, int count) {
        return (page + 1) + " / " + count;
    }
}
