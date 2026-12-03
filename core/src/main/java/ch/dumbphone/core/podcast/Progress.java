package ch.dumbphone.core.podcast;

/** Download progress for the notification. */
public final class Progress {
    private Progress() {}

    /** 0 to 100; 0 when the server did not give the size. */
    public static int percent(long done, long total) {
        return total > 0 ? (int) (done * 100 / total) : 0;
    }
}
