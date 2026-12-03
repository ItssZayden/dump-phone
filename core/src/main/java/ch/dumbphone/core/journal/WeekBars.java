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
        if (days == 0) return null;
        return days == 1 ? "1 jour de lecture" : days + " jours d'affilée";
    }
}
