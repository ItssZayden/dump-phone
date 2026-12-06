package ch.dumbphone.core.podcast;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class AutoDownloadTest {
    private static final long DAY = 86_400_000L;
    private static final long NOW = 1_800_000_000_000L;

    private static FeedItem item(String title, long age) {
        return new FeedItem(title, "https://x/" + title + ".mp3", NOW - age, 0);
    }

    private static List<String> titles(List<FeedItem> items) {
        String[] names = new String[items.size()];
        for (int i = 0; i < names.length; i++) names[i] = items.get(i).title;
        return Arrays.asList(names);
    }

    @Test public void theTwoNewestOfTheWeekAreTaken() {
        List<FeedItem> feed = Arrays.asList(item("old", 9 * DAY), item("b", 2 * DAY), item("a", DAY),
                item("c", 3 * DAY));
        assertEquals(Arrays.asList("a", "b"), titles(AutoDownload.pick(feed, NOW, item -> false)));
    }

    @Test public void episodesAlreadyHereOrHeardAreSkipped() {
        List<FeedItem> feed = Arrays.asList(item("a", DAY), item("b", 2 * DAY), item("c", 3 * DAY));
        assertEquals(Arrays.asList("b", "c"), titles(AutoDownload.pick(feed, NOW, item -> item.title.equals("a"))));
    }

    @Test public void undatedOrWeekOldEpisodesAreNeverTakenOnesAheadOfTheClockAre() {
        List<FeedItem> feed = Arrays.asList(new FeedItem("undated", "https://x/u.mp3", 0, 0), item("week", 7 * DAY),
                item("justIn", 7 * DAY - 1), item("ahead", -DAY));
        assertEquals(Arrays.asList("ahead", "justIn"), titles(AutoDownload.pick(feed, NOW, item -> false)));
        assertEquals(Collections.emptyList(), AutoDownload.pick(Collections.<FeedItem>emptyList(), NOW, item -> false));
    }

    @Test public void anEpisodeJustSevenDaysOldIsNotTaken() {
        assertEquals(Collections.emptyList(), AutoDownload.pick(Arrays.asList(item("week", 7 * DAY)), NOW, item -> false));
    }
}
