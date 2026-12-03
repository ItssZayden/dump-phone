package ch.dumbphone.core;

import java.util.Locale;

/** Human-readable durations shared by the journal and the player. */
public final class Durations {
    private Durations() {}

    /** "42 min" under an hour, "1 h 05" above. */
    public static String human(long seconds) {
        long minutes = seconds / 60;
        if (minutes < 60) return minutes + " min";
        return String.format(Locale.ROOT, "%d h %02d", minutes / 60, minutes % 60);
    }

    /** Player clock: "2:03" or "1:02:03". */
    public static String clock(long millis) {
        long total = millis / 1000;
        long h = total / 3600, m = (total / 60) % 60, s = total % 60;
        if (h > 0) return String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.ROOT, "%d:%02d", m, s);
    }
}
