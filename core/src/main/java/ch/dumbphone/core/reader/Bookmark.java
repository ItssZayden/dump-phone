package ch.dumbphone.core.reader;

/** A place in a book the reader wants to find again, named after its chapter and progress. */
public final class Bookmark {
    public final BookPosition at;
    public final String label;

    public Bookmark(BookPosition at, String label) {
        this.at = at;
        this.label = label;
    }
}
