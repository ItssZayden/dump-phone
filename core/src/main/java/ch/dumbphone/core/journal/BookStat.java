package ch.dumbphone.core.journal;

/** Time spent on one book and how far into it the reader got. */
public final class BookStat {
    public final Book book;
    public final long seconds;
    /** Share of distinct pages read, from 0 to 1. */
    public final double progress;
    public final long lastRead;

    BookStat(Book book, long seconds, double progress, long lastRead) {
        this.book = book;
        this.seconds = seconds;
        this.progress = progress;
        this.lastRead = lastRead;
    }
}
