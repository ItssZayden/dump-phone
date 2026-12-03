package ch.dumbphone.core.journal;

/** A daily reading goal in minutes, drawn as a ring that fills up. */
public final class ReadingGoal {
    public static final int[] CHOICES = {10, 20, 30, 45, 60};
    private static final int DEFAULT = 20;

    private ReadingGoal() {}

    /** From 0 to 1. */
    public static double fraction(long todaySeconds, int goalMinutes) {
        return Math.min(1.0, todaySeconds / (goalMinutes * 60.0));
    }

    public static String label(long todaySeconds, int goalMinutes) {
        long minutes = todaySeconds / 60;
        if (minutes >= goalMinutes) return "Objectif atteint";
        return minutes + " / " + goalMinutes + " min";
    }

    /** One of {@link #CHOICES}; 20 minutes otherwise. */
    public static int decode(String stored) {
        for (int choice : CHOICES) {
            if (String.valueOf(choice).equals(stored)) return choice;
        }
        return DEFAULT;
    }
}
