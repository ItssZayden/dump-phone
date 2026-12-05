package ch.dumbphone.core.reader;

/** A line of a table of contents, of a book or of a PDF. */
public interface Heading {
    String title();

    /** 0 for a top-level entry, 1 for an entry under it, and so on. */
    int depth();
}
