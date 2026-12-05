package ch.dumbphone.core.journal;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Everything the journal screen shows. */
public final class JournalSummary {
    public final long todaySeconds;
    public final long weekSeconds;
    /** All the time read. */
    public final long totalSeconds;
    /** Seconds read on each of the last seven days, oldest first, today last. */
    public final long[] lastSevenDays;
    /** Books with any reading, most recently read first. */
    public final List<BookStat> books;
    /** Seconds read on each day that has any reading, the day counted from 1 January 1970. */
    public final Map<Long, Long> secondsPerDay;

    JournalSummary(long todaySeconds, long weekSeconds, long totalSeconds, long[] lastSevenDays, List<BookStat> books,
                   Map<Long, Long> secondsPerDay) {
        this.todaySeconds = todaySeconds;
        this.weekSeconds = weekSeconds;
        this.totalSeconds = totalSeconds;
        this.lastSevenDays = lastSevenDays;
        this.books = Collections.unmodifiableList(books);
        this.secondsPerDay = Collections.unmodifiableMap(secondsPerDay);
    }
}
