package ch.dumbphone.core.player;

/** When an episode counts as listened, and when a listened episode may leave the phone. */
public final class Listened {
    /** The credits and the "see you next week" are not worth waiting for. */
    private static final long END_MARGIN_MS = 30_000;
    private static final long KEEP_MS = 7 * 86_400_000L;

    private Listened() {}

    public static boolean isFinished(Audiobook episode, Position at) {
        return episode.remainingMs(at) <= END_MARGIN_MS;
    }

    /** True the first time a book or episode reaches its end; music is never marked. */
    public static boolean isNewlyFinished(Audiobook book, Position at, long finishedAt) {
        return !book.isMusic() && finishedAt == 0 && isFinished(book, at);
    }

    /** {@code finishedAt} is 0 for an episode not listened to the end. */
    public static boolean shouldDelete(boolean autoDelete, long finishedAt, long now) {
        return autoDelete && finishedAt > 0 && isExpired(finishedAt, now);
    }

    /** Added after an episode's details once it was heard to its end. */
    public static String mark(long finishedAt) {
        return finishedAt > 0 ? "  ·  Écouté" : "";
    }

    public static boolean isExpired(long finishedAt, long now) {
        return now - finishedAt > KEEP_MS;
    }
}
