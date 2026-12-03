package ch.dumbphone.core.player;

/** How much to shrink an embedded cover while decoding it: memory is short on old phones. */
public final class CoverSampling {
    private CoverSampling() {}

    /** The largest power of two that keeps the shorter side at least {@code shownPx}. */
    public static int factor(int width, int height, int shownPx) {
        int shorter = Math.min(width, height);
        int factor = 1;
        while (shorter / (factor * 2) >= shownPx) factor *= 2;
        return factor;
    }
}
