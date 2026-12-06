package ch.dumbphone.core.podcast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Which episodes of a show are downloaded at night by themselves: the two newest that came out in the last seven
 * days and are neither on the phone nor already heard. Older ones are never taken: a new show does not fill the card.
 */
public final class AutoDownload {
    private static final int MOST = 2;
    private static final long WEEK_MS = 7 * 86_400_000L;

    /** Says whether an episode is already on the phone, waits to be downloaded, or was heard. */
    public interface Known {
        boolean has(FeedItem item);
    }

    private AutoDownload() {}

    /** The newest first. */
    public static List<FeedItem> pick(List<FeedItem> feed, long now, Known known) {
        List<FeedItem> recent = new ArrayList<>();
        for (FeedItem item : feed) {
            if (item.published > now - WEEK_MS && !known.has(item)) recent.add(item);
        }
        Collections.sort(recent, NEWEST_FIRST);
        return recent.subList(0, Math.min(MOST, recent.size()));
    }

    private static final Comparator<FeedItem> NEWEST_FIRST = (a, b) -> Long.compare(b.published, a.published);
}
