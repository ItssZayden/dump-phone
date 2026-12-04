package ch.dumbphone.core.journal;

/** How the week chart draws its bars, and how the streak reads. */
public final class WeekBars {
    public enum Style { EMPTY, READ, TODAY }

    private static final int TODAY = 6;

    private WeekBars() {}

    /** Each day's reading as a share of the busiest day, from 0 to 1. */
    public static double[] heights(long[] seconds) {
        long max = 0;
        for (long s : seconds) max = Math.max(max, s);
        double[] heights = new double[seconds.length];
        for (int i = 0; i < seconds.length && max > 0; i++) heights[i] = seconds[i] / (double) max;
        return heights;
    }

    public static Style style(int index, long seconds) {
        if (index == TODAY) return Style.TODAY;
        return seconds > 0 ? Style.READ : Style.EMPTY;
    }

    /** Null when there is no streak to show. */
    public static String streakText(int days) {
        return counted(days, null, "1 jour de lecture", " jours d'affilée");
    }

    /** A streak in words: {@code none} for no day, {@code one} for a single day, else the count and {@code many}. */
    public static String counted(int days, String none, String one, String many) {
        if (days == 0) return none;
        return days == 1 ? one : days + many;
    }
}
