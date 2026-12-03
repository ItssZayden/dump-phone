package ch.dumbphone.core.notes;

/** A note file as the list sees it: its name and when it last changed. */
public final class NoteRef {
    public final String name;
    public final long modified;

    public NoteRef(String name, long modified) {
        this.name = name;
        this.modified = modified;
    }

    @Override public String toString() {
        return name;
    }
}
