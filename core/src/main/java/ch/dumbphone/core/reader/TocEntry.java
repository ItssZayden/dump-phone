package ch.dumbphone.core.reader;

/** A line of a book's table of contents: where it leads, and how deep it sits. */
public final class TocEntry implements Heading {
    public final String title;
    /** Archive path of the chapter file. */
    public final String path;
    /** Element id inside the chapter, or "" for its start. */
    public final String anchor;
    /** 0 for a top-level entry, 1 for an entry under it, and so on. */
    public final int depth;

    public TocEntry(String title, String path, String anchor, int depth) {
        this.title = title;
        this.path = path;
        this.anchor = anchor;
        this.depth = depth;
    }

    @Override public String title() {
        return title;
    }

    @Override public int depth() {
        return depth;
    }
}
