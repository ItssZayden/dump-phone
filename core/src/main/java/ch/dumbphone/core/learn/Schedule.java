package ch.dumbphone.core.learn;

/**
 * Spaced repetition, after SM-2: a card known comes back after a longer and longer wait; a card forgotten
 * comes back the same day and then grows more slowly.
 */
public final class Schedule {
    private static final double LEAST_EASE = 1.3;
    private static final int FIRST_EASY = 4;
    private static final int SECOND_GOOD = 3;

    private Schedule() {}

    public static CardState next(CardState state, Grade grade, long today) {
        int interval = interval(state, grade);
        return new CardState(interval, ease(state.ease, grade), today + interval);
    }

    private static int interval(CardState state, Grade grade) {
        switch (grade) {
            case AGAIN: return 0;
            case HARD: return Math.max(1, (int) Math.round(state.interval * 1.2));
            case EASY: return Math.max(FIRST_EASY, (int) Math.round(state.interval * state.ease * 1.3));
            default: return good(state);
        }
    }

    /** The first two good answers wait one day, then three; after that the wait is multiplied. */
    private static int good(CardState state) {
        if (state.interval == 0) return 1;
        return state.interval == 1 ? SECOND_GOOD : (int) Math.round(state.interval * state.ease);
    }

    private static double ease(double ease, Grade grade) {
        switch (grade) {
            case AGAIN: return Math.max(LEAST_EASE, ease - 0.2);
            case HARD: return Math.max(LEAST_EASE, ease - 0.15);
            case EASY: return ease + 0.15;
            default: return ease;
        }
    }

    /** How long the card will wait after this answer, to show on its button. */
    public static String wait(CardState state, Grade grade) {
        int days = interval(state, grade);
        if (days == 0) return "aujourd'hui";
        if (days < 30) return days + " j";
        if (days < 365) return days / 30 + " mois";
        return days / 365 == 1 ? "1 an" : days / 365 + " ans";
    }
}
