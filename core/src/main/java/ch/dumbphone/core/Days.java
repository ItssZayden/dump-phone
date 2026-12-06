package ch.dumbphone.core;

/** Calendar days as plain numbers, so day logic stays free of time-zone objects. */
public final class Days {
    private static final long SECONDS_PER_DAY = 86_400;
    /** The months as French dates write them short, from January. */
    public static final String[] MONTHS = {"janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août",
            "sept.", "oct.", "nov.", "déc."};

    private Days() {}

    /** The local day number (days since 1970-01-01) of an instant, given the zone offset. */
    public static long localDay(long epochSeconds, int offsetSeconds) {
        return Math.floorDiv(epochSeconds + offsetSeconds, SECONDS_PER_DAY);
    }

    /** The day as its date, "2026-12-06" (the proleptic Gregorian calendar, as java.time has it). */
    public static String date(long day) {
        long z = day + 719_468;
        long era = Math.floorDiv(z, 146_097);
        long ofEra = z - era * 146_097;
        long yearOfEra = (ofEra - ofEra / 1460 + ofEra / 36_524 - ofEra / 146_096) / 365;
        long ofYear = ofEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100);
        long shifted = (5 * ofYear + 2) / 153; // months from March
        long dayOfMonth = ofYear - (153 * shifted + 2) / 5 + 1;
        long month = shifted < 10 ? shifted + 3 : shifted - 9;
        long year = yearOfEra + era * 400 + (month <= 2 ? 1 : 0);
        return String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", year, month, dayOfMonth);
    }

    /** The next instant, after {@code epochSeconds}, when the local clock shows {@code hour}:00. */
    public static long nextAt(long epochSeconds, int offsetSeconds, int hour) {
        long at = localDay(epochSeconds, offsetSeconds) * SECONDS_PER_DAY + hour * 3600L - offsetSeconds;
        return at > epochSeconds ? at : at + SECONDS_PER_DAY;
    }

    /** A stable choice among {@code count} items that changes once per day. */
    public static int pick(long day, int count) {
        return (int) Math.floorMod(day, (long) count);
    }
}
