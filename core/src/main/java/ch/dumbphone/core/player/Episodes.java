package ch.dumbphone.core.player;

import ch.dumbphone.core.Sorted;
import java.util.List;

/** Podcast episodes in the order people want them: the latest download first. */
public final class Episodes {
    private Episodes() {}

    public static List<Episode> newestFirst(List<Episode> episodes) {
        return Sorted.copy(episodes, (a, b) -> Long.compare(b.modified, a.modified));
    }
}
