package ch.dumbphone.core.player;

/** When an episode counts as listened, and when a listened episode may leave the phone. */
public final class Listened {
    /** The credits and the "see you next week" are not worth waiting for. */
    private static final long END_MARGIN_MS = 30_000;
    private static final long DAY_MS = 86_400_000L;
    /** How many days a listened episode stays on the phone; {@link #NEVER} keeps it. */
    public static final int[] KEEP_DAYS = {0, 1, 3, 7, 14, 30};
    public static final int NEVER = 0;
    /** The days of the old on/off switch, and of a count no longer offered. */
    private static final int USUAL_DAYS = 7;

    private Listened() {}

    public static boolean isFinished(Audiobook episode, Position at) {
        return episode.remainingMs(at) <= END_MARGIN_MS;
    }

    /** True the first time a book or episode reaches its end; music is never marked. */
    public static boolean isNewlyFinished(Audiobook book, Position at, long finishedAt) {
        return !book.isMusic() && finishedAt == 0 && isFinished(book, at);
    }

    /** {@code finishedAt} is 0 for an episode not listened to the end. */
    public static boolean shouldDelete(int keepDays, long finishedAt, long now) {
        return keepDays != NEVER && finishedAt > 0 && now - finishedAt > keepDays * DAY_MS;
    }

    /**
     * The days kept: {@code stored}, or -1 when none was kept yet; then the old switch says 7 days or never.
     * A count no longer offered is 7 days.
     */
    public static int keepDays(int stored, boolean oldSwitch) {
        if (stored == -1) return oldSwitch ? USUAL_DAYS : NEVER;
        for (int days : KEEP_DAYS) {
            if (days == stored) return days;
        }
        return USUAL_DAYS;
    }

    /** "Écoutés effacés : après 7 jours", for the button. */
    public static String keepLabel(int keepDays) {
        return "Écoutés effacés : " + choice(keepDays).toLowerCase(java.util.Locale.ROOT);
    }

    /** "Jamais", "Après 1 jour"…, for the dialog, in the order of {@link #KEEP_DAYS}. */
    public static String[] keepChoices() {
        String[] choices = new String[KEEP_DAYS.length];
        for (int i = 0; i < choices.length; i++) choices[i] = choice(KEEP_DAYS[i]);
        return choices;
    }

    private static String choice(int days) {
        if (days == NEVER) return "Jamais";
        return "Après " + days + (days == 1 ? " jour" : " jours");
    }

    /** Added after an episode's details once it was heard to its end. */
    public static String mark(long finishedAt) {
        return finishedAt > 0 ? "  ·  Écouté" : "";
    }
}
