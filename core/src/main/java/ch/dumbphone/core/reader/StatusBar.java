package ch.dumbphone.core.reader;

import ch.dumbphone.core.Durations;
import java.util.Locale;

/**
 * The bar under the page, as in KOReader: where the reader is on the left, the time and the battery in the middle,
 * what is left on the right. A tap on the bar shows the next of its {@value #MODES} modes: share of the book and
 * pages left in the chapter; page of the book and time left in the chapter; page of the book and time left in it.
 */
public final class StatusBar {
    public static final int MODES = 3;

    private StatusBar() {}

    /** What the bar needs to know: the share read, and page {@code page} (from 0) of {@code chapter}. */
    public static final class Figures {
        final double overall;
        final int current;
        final int total;
        final int chapterLeft;
        final int secondsPerPage;

        public Figures(double overall, BookPages book, int chapter, int page, int secondsPerPage) {
            this.overall = overall;
            this.current = book.number(chapter, page);
            this.total = book.total();
            this.chapterLeft = book.pages(chapter) - page - 1;
            this.secondsPerPage = secondsPerPage;
        }
    }

    public static String left(int mode, Figures f) {
        if (mode == 0) return Math.round(f.overall * 100) + " %";
        return "p. " + f.current + " / " + f.total;
    }

    public static String right(int mode, Figures f) {
        switch (mode) {
            case 0: return "Chapitre : " + f.chapterLeft + " p.";
            case 1: return "Chapitre : " + time(f.chapterLeft * f.secondsPerPage);
            default: return "Livre : " + time((long) (f.total - f.current) * f.secondsPerPage);
        }
    }

    /** Whole minutes, rounded up: a page left is never "0 min". */
    private static String time(long seconds) {
        return Durations.human((seconds + 59) / 60 * 60);
    }

    public static int next(int mode) {
        return (mode + 1) % MODES;
    }

    /** A mode kept from before; an unknown one gives the first. */
    public static int mode(int stored) {
        return stored < MODES ? Math.max(0, stored) : 0;
    }

    /** The names of the modes, for the menu. */
    public static String[] labels() {
        return new String[] {"Pourcentage du livre, pages du chapitre", "Page du livre, temps du chapitre",
                "Page du livre, temps du livre"};
    }

    /** The time and the battery at the foot of the top menu, as KOReader writes them. */
    public static String menuClock(int hour, int minute, int battery) {
        return String.format(Locale.ROOT, "%02d:%02d · %d%%", hour, minute, battery);
    }

    public static String clock(int hour, int minute, int battery) {
        return String.format(Locale.ROOT, "%02d:%02d  ·  %d %%", hour, minute, battery);
    }
}
