package ch.dumbphone.core.learn;

import ch.dumbphone.core.journal.WeekBars;

/**
 * The evening reminder: at {@value #HOUR} h, a streak not yet kept today is in danger, since it ends at midnight
 * (unless a freeze saves it). Nothing is said when the day is kept or when there is no streak to lose.
 */
public final class StreakReminder {
    public static final int HOUR = 20;
    public static final String TITLE = "Série en danger";

    private StreakReminder() {}

    /** What the reminder says on {@code today}; null when there is nothing to say. */
    public static String text(LearnProgress progress, long today) {
        int streak = progress.streak(today);
        if (progress.lit(today) || streak == 0) return null;
        return "Ta série de " + WeekBars.counted(streak, "", "1 jour", " jours")
                + " est en danger : quelques cartes ou un peu de lecture avant minuit la gardent.";
    }
}
