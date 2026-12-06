package ch.dumbphone.core.reader;

import ch.dumbphone.core.Days;
import ch.dumbphone.core.Durations;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

/**
 * What SumiFlow's reading log says about one book: the time spent, the pages turned, the days it was read, how far
 * it is, and when it should end at the pace kept so far (progress made between the first and the last day read).
 */
public final class BookStats {
    private static final String[] MONTHS = {"janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août",
            "sept.", "oct.", "nov.", "déc."};
    private static final long DAY_S = 86_400L;

    public final long seconds;
    public final int pages;
    public final int days;
    public final double progress;
    private final double firstProgress;
    private final long firstSecond;
    private final long lastSecond;
    private final TimeZone zone;

    private BookStats(Builder b, TimeZone zone) {
        seconds = b.seconds;
        pages = b.pages;
        days = b.dates.size();
        progress = b.lastProgress;
        firstProgress = b.firstProgress;
        firstSecond = b.firstSecond;
        lastSecond = b.lastSecond;
        this.zone = zone;
    }

    public static BookStats of(String log, String key, TimeZone zone) {
        Builder b = new Builder(zone);
        for (String line : String.valueOf(log).split("\n")) b.add(line.split("\t"), key);
        return new BookStats(b, zone);
    }

    /** For the book's statistics window; {@code now} in epoch milliseconds. */
    public List<String> lines(long now) {
        if (pages == 0) return Arrays.asList("Pas encore de lecture dans SumiFlow");
        List<String> lines = new ArrayList<>();
        lines.add("Temps de lecture : " + Durations.human(seconds));
        lines.add("Pages lues : " + pages + " · " + perPage(seconds / pages) + " par page");
        lines.add("Jours de lecture : " + days + ", depuis le " + date(firstSecond));
        lines.add("Lu : " + Math.round(progress * 100) + " %");
        lines.add("Fin estimée : " + end());
        return lines;
    }

    private static String perPage(long secondsPerPage) {
        return secondsPerPage < 60 ? secondsPerPage + " s" : Durations.human(secondsPerPage);
    }

    /** The progress of each calendar day from the first to the last read, carried over what is left. */
    private String end() {
        double gained = progress - firstProgress;
        if (gained <= 0) return "pas encore assez de lecture";
        long span = dayOf(lastSecond, zone) - dayOf(firstSecond, zone) + 1;
        long daysLeft = (long) Math.ceil((1 - progress) / (gained / span));
        return "vers le " + date(lastSecond + daysLeft * DAY_S);
    }

    private static long dayOf(long epochSecond, TimeZone zone) {
        return Days.localDay(epochSecond, zone.getOffset(epochSecond * 1000) / 1000);
    }

    private String date(long epochSecond) {
        Calendar day = Calendar.getInstance(zone);
        day.setTimeInMillis(epochSecond * 1000);
        return day.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[day.get(Calendar.MONTH)];
    }

    /** Sums the book's "read" lines; a glance (0 s) is no page, an unreadable line is left out. */
    private static final class Builder {
        private final TimeZone zone;
        private final Set<Long> dates = new HashSet<>();
        private long seconds;
        private int pages;
        private double firstProgress;
        private double lastProgress;
        private long firstSecond;
        private long lastSecond;

        Builder(TimeZone zone) {
            this.zone = zone;
        }

        void add(String[] f, String key) {
            if (f.length != 5 || !f[0].equals("read") || !f[1].equals(key)) return;
            try {
                page(Long.parseLong(f[2]), Integer.parseInt(f[3]), Double.parseDouble(f[4]));
            } catch (NumberFormatException unreadable) {
                // the line is left out
            }
        }

        private void page(long start, int pageSeconds, double at) {
            if (pageSeconds <= 0) return;
            if (pages == 0) first(start, at);
            seconds += pageSeconds;
            pages++;
            lastProgress = at;
            lastSecond = start;
            dates.add(dayOf(start, zone));
        }

        private void first(long start, double at) {
            firstSecond = start;
            firstProgress = at;
        }
    }
}
