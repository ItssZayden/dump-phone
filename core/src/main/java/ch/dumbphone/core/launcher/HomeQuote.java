package ch.dumbphone.core.launcher;

import ch.dumbphone.core.Days;
import java.util.List;

/** The home screen quote: the user's own words, or a quote of the day when they leave it empty. */
public final class HomeQuote {
    /** Shown until the user writes their own. */
    public static final String DEFAULT = "Try alone,\nfail alone,\nWIN ALONE.";

    private HomeQuote() {}

    /** One line for the settings screen. */
    public static String describe(String stored) {
        String own = editable(stored);
        return own.trim().isEmpty() ? "Citation du jour" : own;
    }

    /** What the edit field starts with. */
    public static String editable(String stored) {
        return stored == null ? DEFAULT : stored;
    }

    /** {@code stored} is null when never set, empty when the user chose the quote of the day. */
    public static Quotes.Quote choose(String stored, List<Quotes.Quote> daily, long day) {
        String own = editable(stored).trim();
        if (own.isEmpty()) return daily.get(Days.pick(day, daily.size()));
        return new Quotes.Quote(own, "");
    }
}
