package ch.dumbphone.core.player;

/** Where listening stands: a chapter index and an offset inside it. */
public final class Position {
    public static final Position START = new Position(0, 0);

    public final int chapter;
    public final long offsetMs;

    public Position(int chapter, long offsetMs) {
        this.chapter = chapter;
        this.offsetMs = offsetMs;
    }

    /** Stored form, read back by {@link Audiobook#restore(String)}. */
    public String encode() {
        return chapter + ":" + offsetMs;
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof Position)) return false;
        Position p = (Position) o;
        return p.chapter == chapter && p.offsetMs == offsetMs;
    }

    @Override public int hashCode() {
        return java.util.Arrays.hashCode(new long[] {chapter, offsetMs});
    }

    @Override public String toString() {
        return encode();
    }
}
