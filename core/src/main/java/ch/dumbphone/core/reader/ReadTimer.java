package ch.dumbphone.core.reader;

/** Time on a page that counts as reading, as KOReader counts it: not a glance, not a long pause. */
public final class ReadTimer {
    private static final long MIN_MS = 5_000;
    private static final int MAX_SECONDS = 120;

    private ReadTimer() {}

    public static int seconds(long shownMs) {
        if (shownMs < MIN_MS) return 0;
        return (int) Math.min(MAX_SECONDS, shownMs / 1000);
    }
}
