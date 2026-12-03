package ch.dumbphone.core.podcast;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;

/** One episode announced by a feed: its title, its audio link, when it came out, how long it lasts. */
public final class FeedItem {
    public final String title;
    public final String url;
    /** Epoch milliseconds; 0 when the feed gives no readable date. */
    public final long published;
    /** 0 when the feed does not say. */
    public final long durationMs;

    public FeedItem(String title, String url, long published, long durationMs) {
        this.title = title;
        this.url = url;
        this.published = published;
        this.durationMs = durationMs;
    }

    /** RSS dates, e.g. "Fri, 06 Nov 2026 06:42:00 +0100". */
    public static long parseDate(String text) {
        if (text == null) return 0;
        try {
            return new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH).parse(text.trim()).getTime();
        } catch (ParseException unreadable) {
            return 0;
        }
    }

    /** "754", "2:05" or "01:02:03". */
    public static long parseDuration(String text) {
        if (text == null) return 0;
        long seconds = 0;
        for (String part : text.trim().split(":")) {
            if (!part.matches("\\d+")) return 0;
            seconds = seconds * 60 + Long.parseLong(part);
        }
        return seconds * 1000;
    }
}
