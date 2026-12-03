package ch.dumbphone.core.player;

/** One audio file of an audiobook. */
public final class Chapter {
    public final String fileName;
    public final String title;
    public final long durationMs;

    public Chapter(String fileName, String title, long durationMs) {
        this.fileName = fileName;
        this.title = title;
        this.durationMs = durationMs;
    }

    @Override public String toString() {
        return fileName;
    }
}
