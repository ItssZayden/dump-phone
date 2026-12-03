package ch.dumbphone.core.journal;

/** A book as KOReader's statistics (or SumiFlow's reading log) know it. */
public final class Book {
    public final long id;
    public final String title;
    public final String authors;
    public final int pages;
    /** How far the reader says the book was read (0 to 1), or -1: then the pages read count instead. */
    public final double knownProgress;

    public Book(long id, String title, String authors, int pages) {
        this(id, title, authors, pages, -1);
    }

    public Book(long id, String title, String authors, int pages, double knownProgress) {
        this.id = id;
        this.title = title;
        this.authors = authors;
        this.pages = pages;
        this.knownProgress = knownProgress;
    }
}
