package ch.dumbphone.core.journal;

import java.util.Collections;
import java.util.List;

/** Everything the journal screen shows. */
public final class JournalSummary {
    public final long todaySeconds;
    public final long weekSeconds;
    public final int streakDays;
    /** Seconds read on each of the last seven days, oldest first, today last. */
    public final long[] lastSevenDays;
    /** Books with any reading, most recently read first. */
    public final List<BookStat> books;

    JournalSummary(long todaySeconds, long weekSeconds, int streakDays, long[] lastSevenDays, List<BookStat> books) {
        this.todaySeconds = todaySeconds;
        this.weekSeconds = weekSeconds;
        this.streakDays = streakDays;
        this.lastSevenDays = lastSevenDays;
        this.books = Collections.unmodifiableList(books);
    }
}
