package ch.dumbphone.core.reader;

import java.util.List;

/** A PDF's own table of contents, flattened in reading order: each entry with its depth and the page it opens. */
public final class PdfOutline {
    /** One line of the table of contents. */
    public static final class Entry implements Heading {
        public final String title;
        /** 0 for a top-level entry, 1 for an entry under it, and so on. */
        public final int depth;
        /** Counting from 0. */
        public final int page;

        /** A PDF may give an entry no title. */
        public Entry(String title, int depth, int page) {
            this.title = title == null ? "" : title;
            this.depth = depth;
            this.page = page;
        }

        @Override public String title() {
            return title;
        }

        @Override public int depth() {
            return depth;
        }
    }

    private PdfOutline() {}

    /** The entry the reader is in: the last one starting on or before {@code page}; -1 before the first. */
    public static int current(List<Entry> entries, int page) {
        int found = -1;
        for (int i = 0; i < entries.size(); i++) found = entries.get(i).page <= page ? i : found;
        return found;
    }
}
