package ch.dumbphone.core.launcher;

/** The words of the pause before a distracting app: what it is, how the reading goes, what to do instead. */
public final class PauseText {
    private PauseText() {}

    public static String title(String app) {
        return "Respire. Tu ouvres " + app + ".";
    }

    public static String reading(int minutes, int goal) {
        String done = minutes == 0 ? "Tu n'as pas encore lu aujourd'hui." : "Tu as lu " + minutes(minutes) + " aujourd'hui.";
        return done + "\n" + (minutes >= goal ? "Objectif atteint." : "Il te manque " + minutes(goal - minutes) + " pour ton objectif.");
    }

    public static String readInstead(int minutes, int goal) {
        return minutes >= goal ? "Lire à la place" : "Lire " + minutes(goal - minutes) + " à la place";
    }

    public static String open(String app, int secondsLeft) {
        return secondsLeft > 0 ? "Ouvrir " + app + " (dans " + secondsLeft + " s)" : "Ouvrir " + app;
    }

    private static String minutes(int count) {
        return count + (count == 1 ? " minute" : " minutes");
    }
}
