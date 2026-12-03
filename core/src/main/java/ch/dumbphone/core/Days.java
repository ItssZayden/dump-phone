package ch.dumbphone.core;

/** Calendar days as plain numbers, so day logic stays free of time-zone objects. */
public final class Days {
    private static final long SECONDS_PER_DAY = 86_400;

    private Days() {}

    /** The local day number (days since 1970-01-01) of an instant, given the zone offset. */
    public static long localDay(long epochSeconds, int offsetSeconds) {
        return Math.floorDiv(epochSeconds + offsetSeconds, SECONDS_PER_DAY);
    }

    /** A stable choice among {@code count} items that changes once per day. */
    public static int pick(long day, int count) {
        return (int) Math.floorMod(day, (long) count);
    }
}
