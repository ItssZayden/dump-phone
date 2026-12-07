package ch.dumbphone.core.reader;

import java.util.Arrays;

/**
 * Finds where the ink is on a page, so that the white margins can be left off the screen. One crop serves the
 * whole document, the union of a few sample pages: the text keeps its size from page to page, and a page with
 * a lone title is not blown up.
 */
public final class PageCrop {
    private PageCrop() {}

    /**
     * The part of the page with ink, as {left, top, right, bottom} (right and bottom excluded), with a small
     * margin around it. A row or column needs a few dark pixels to count, so specks of dust on a scan do
     * not; a page with no ink is kept whole.
     */
    public static int[] content(int[] argb, int width, int height) {
        int[] rows = new int[height];
        int[] columns = new int[width];
        for (int i = 0; i < argb.length; i++) count(rows, columns, i / width, i % width, isInk(argb[i]));
        int[] across = span(columns, height / 200 + 1);
        int[] down = span(rows, width / 200 + 1);
        int margin = Math.max(width, height) / 50;
        return new int[] {Math.max(0, across[0] - margin), Math.max(0, down[0] - margin),
                Math.min(width, across[1] + margin), Math.min(height, down[1] + margin)};
    }

    /** No row nor column holds enough dark pixels to be print: a white page, maybe with a speck of dust. */
    public static boolean blank(int[] argb, int width, int height) {
        int[] rows = new int[height];
        int[] columns = new int[width];
        for (int i = 0; i < argb.length; i++) count(rows, columns, i / width, i % width, isInk(argb[i]));
        return max(rows) < width / 200 + 1 && max(columns) < height / 200 + 1;
    }

    private static int max(int[] counts) {
        int most = 0;
        for (int c : counts) most = Math.max(most, c);
        return most;
    }

    private static void count(int[] rows, int[] columns, int y, int x, boolean ink) {
        if (!ink) return;
        rows[y]++;
        columns[x]++;
    }

    /** Dark enough to be print, not the grey or yellow of old paper. */
    private static boolean isInk(int argb) {
        int r = argb >> 16 & 0xff, g = argb >> 8 & 0xff, b = argb & 0xff;
        return r * 299 + g * 587 + b * 114 < 128000;
    }

    /** From the first to after the last line holding at least {@code least} dark pixels; all of it if none does. */
    private static int[] span(int[] counts, int least) {
        int first = 0;
        while (first < counts.length && counts[first] < least) first++;
        int end = counts.length;
        while (end > first && counts[end - 1] < least) end--;
        return first == end ? new int[] {0, counts.length} : new int[] {first, end};
    }

    /** A box in pixels as shares of the page's width and height. */
    public static float[] share(int[] box, int width, int height) {
        return new float[] {box[0] / (float) width, box[1] / (float) height, box[2] / (float) width, box[3] / (float) height};
    }

    /** The smallest box holding both. */
    public static float[] union(float[] a, float[] b) {
        return new float[] {Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[2], b[2]), Math.max(a[3], b[3])};
    }

    /** Seven pages spread from an eighth of the way to seven eighths, so the cover is left out; fewer in a short document. */
    public static int[] samples(int pages) {
        int[] picked = new int[7];
        int n = 0;
        for (int k = 1; k <= 7; k++) n = addNew(picked, n, pages * k / 8);
        return Arrays.copyOf(picked, n);
    }

    /** The pages come in order, so a repeat can only be the last one added. */
    private static int addNew(int[] picked, int n, int page) {
        if (n > 0 && picked[n - 1] == page) return n;
        picked[n] = page;
        return n + 1;
    }

    /** A crop as text, to be kept between openings: finding it on a scan takes a few seconds. */
    public static String encode(float[] crop) {
        return crop[0] + "," + crop[1] + "," + crop[2] + "," + crop[3];
    }

    /** Null when there is no crop kept, or the text is not one. */
    public static float[] decode(String kept) {
        String[] parts = String.valueOf(kept).split(",");
        if (parts.length != 4) return null;
        try {
            return new float[] {Float.parseFloat(parts[0]), Float.parseFloat(parts[1]), Float.parseFloat(parts[2]),
                    Float.parseFloat(parts[3])};
        } catch (NumberFormatException broken) {
            return null;
        }
    }
}
