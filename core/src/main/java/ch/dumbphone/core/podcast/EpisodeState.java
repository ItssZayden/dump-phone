package ch.dumbphone.core.podcast;

/** Where an episode of a feed stands on the phone, and what tapping it does. */
public enum EpisodeState {
    REMOTE("Télécharger"), DOWNLOADING("Téléchargement…"), READY("Écouter");

    public final String action;

    EpisodeState(String action) {
        this.action = action;
    }

    /** A pending download wins: the file may exist half-written under its final name only after renaming. */
    public static EpisodeState of(boolean downloaded, boolean pending) {
        if (pending) return DOWNLOADING;
        return downloaded ? READY : REMOTE;
    }
}
