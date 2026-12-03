package ch.dumbphone.core.journal;

/** One stretch of time spent on one page (a row of KOReader's page_stat_data). */
public final class PageRead {
    public final long bookId;
    public final int page;
    public final long startEpochSeconds;
    public final int durationSeconds;

    public PageRead(long bookId, int page, long startEpochSeconds, int durationSeconds) {
        this.bookId = bookId;
        this.page = page;
        this.startEpochSeconds = startEpochSeconds;
        this.durationSeconds = durationSeconds;
    }
}
