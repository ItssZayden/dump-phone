package ch.dumbphone.core.learn;

/**
 * A goal for the week, softer than the streak: so many days with their goal reached, from Monday to Sunday. Days are
 * local day numbers since 1970-01-01, a Thursday.
 */
public final class WeekGoal {
    public static final int[] GOALS = {3, 4, 5, 6, 7};
    public static final int USUAL = 5;
    /** Day 0 was a Thursday, the fourth day of its week. */
    private static final int THURSDAY = 3;

    private WeekGoal() {}

    /** Days reached from this week's Monday to {@code today}. */
    public static int days(LearnProgress progress, long today) {
        int count = 0;
        for (long day = today - (today + THURSDAY) % 7; day <= today; day++) count += progress.lit(day) ? 1 : 0;
        return count;
    }

    /** "Semaine : 3 / 5 jours", or "Semaine réussie : 5 / 5 jours". */
    public static String label(LearnProgress progress, long today, int goal) {
        int days = days(progress, today);
        return (days >= goal ? "Semaine réussie : " : "Semaine : ") + days + " / " + goal + " jours";
    }

    /** "Semaine 3 / 5", short enough for a chip. */
    public static String chip(LearnProgress progress, long today, int goal) {
        return "Semaine " + days(progress, today) + " / " + goal;
    }

    /** From 0 to 1. */
    public static double share(LearnProgress progress, long today, int goal) {
        return Math.min(1.0, days(progress, today) / (double) goal);
    }

    /** The goal as kept; anything unreadable or out of the list gives {@value #USUAL}. */
    public static int parse(String kept) {
        try {
            int goal = Integer.parseInt(String.valueOf(kept).trim());
            return goal >= GOALS[0] && goal <= GOALS[GOALS.length - 1] ? goal : USUAL;
        } catch (NumberFormatException unreadable) {
            return USUAL;
        }
    }
}
