package ch.dumbphone.core;

/**
 * The contract between Onde's player and the home screen's "now playing" card: the player announces
 * what it plays; the home screen sends play/pause and skip commands. Both apps hold the permission.
 */
public final class NowPlaying {
    /** Signature-level: only apps signed like these two can send commands or receive the state. */
    public static final String PERMISSION = "ch.dumbphone.permission.PLAYER";
    public static final String PLAYER_PACKAGE = "ch.dumbphone.player";
    public static final String PLAYER_SERVICE = "ch.dumbphone.player.PlaybackService";
    public static final String LAUNCHER_PACKAGE = "ch.dumbphone.launcher";

    /** Player to home: the state changed. */
    public static final String ACTION_STATE = "ch.dumbphone.player.STATE";
    /** Home to player: commands. */
    public static final String ACTION_TOGGLE = "ch.dumbphone.player.TOGGLE";
    public static final String ACTION_NEXT = "ch.dumbphone.player.NEXT";
    public static final String ACTION_PREVIOUS = "ch.dumbphone.player.PREVIOUS";
    /** Home to player: say what you play, if anything. */
    public static final String ACTION_REPORT = "ch.dumbphone.player.REPORT";

    public static final String EXTRA_LOADED = "loaded";
    public static final String EXTRA_PLAYING = "playing";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_SUBTITLE = "subtitle";

    private NowPlaying() {}
}
