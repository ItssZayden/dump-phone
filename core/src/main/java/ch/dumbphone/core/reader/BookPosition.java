package ch.dumbphone.core.reader;

/** Where a book stops: a chapter, and how far into it (0 to 1), so a change of font keeps the place. */
public final class BookPosition {
    public final int chapter;
    public final double fraction;

    public BookPosition(int chapter, double fraction) {
        this.chapter = chapter;
        this.fraction = fraction;
    }

    public String encode() {
        return chapter + ":" + fraction;
    }

    /** Reading order: by chapter, then by how far into it. */
    public static int compare(BookPosition a, BookPosition b) {
        int byChapter = Integer.compare(a.chapter, b.chapter);
        return byChapter != 0 ? byChapter : Double.compare(a.fraction, b.fraction);
    }

    /** Unreadable or missing: the start of the book. */
    public static BookPosition decode(String stored) {
        String[] parts = stored == null ? new String[0] : stored.split(":");
        if (parts.length != 2) return new BookPosition(0, 0);
        return new BookPosition(number(parts[0]), fraction(parts[1]));
    }

    private static int number(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static double fraction(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Share of the whole book read, chapters weighed by their size. */
    public static double overall(long[] sizes, BookPosition at) {
        long total = 0, before = 0;
        for (int i = 0; i < sizes.length; i++) {
            total += sizes[i];
            if (i < at.chapter) before += sizes[i];
        }
        if (total == 0) return 0;
        return (before + at.fraction * sizeOf(sizes, at.chapter)) / total;
    }

    private static long sizeOf(long[] sizes, int chapter) {
        return chapter < sizes.length ? sizes[chapter] : 0;
    }

    /** The reverse of {@link #overall}: KOReader keeps only a share of the book. */
    public static BookPosition locate(long[] sizes, double overall) {
        long total = 0;
        for (long s : sizes) total += s;
        double target = overall * total;
        for (int i = 0; i < sizes.length; i++) {
            if (target <= sizes[i] && sizes[i] > 0) return new BookPosition(i, target / sizes[i]);
            target -= sizes[i];
        }
        return sizes.length == 0 ? new BookPosition(0, 0) : new BookPosition(sizes.length - 1, 1.0);
    }
}
