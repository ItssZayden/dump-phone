package ch.dumbphone.core.learn;

import ch.dumbphone.core.journal.WeekBars;

/**
 * The evening reminder: at {@value #HOUR} h, a streak not yet kept today is in danger, since it ends at midnight
 * (unless a freeze saves it). Nothing is said when the day is kept or when there is no streak to lose.
 */
public final class StreakReminder {
    public static final int HOUR = 20;
    public static final String TITLE = "Série en danger";
    public static final String REVIEW_TITLE = "Cartes à revoir";

    private StreakReminder() {}

    /** What the reminder says on {@code today}; null when there is nothing to say. */
    public static String text(LearnProgress progress, long today) {
        int streak = progress.streak(today);
        if (progress.lit(today) || streak == 0) return null;
        return "Ta série de " + WeekBars.counted(streak, "", "1 jour", " jours")
                + " est en danger : quelques cartes ou un peu de lecture avant minuit la gardent.";
    }

    /**
     * The notification's title and text: the streak in danger and the cards due today (of every deck, the words
     * added from the dictionary too), either alone; null when there is nothing to say.
     */
    public static String[] note(LearnProgress progress, long today, int due) {
        String streak = text(progress, today);
        String cards = due == 0 ? null : WeekBars.counted(due, "", "1 carte", " cartes") + " à revoir aujourd'hui.";
        if (streak == null) return cards == null ? null : new String[] {REVIEW_TITLE, cards};
        return new String[] {TITLE, cards == null ? streak : streak + " " + cards};
    }
}

