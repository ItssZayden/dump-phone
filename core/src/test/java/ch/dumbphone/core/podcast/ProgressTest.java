package ch.dumbphone.core.podcast;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ProgressTest {
    @Test public void percentOfAKnownSize() {
        assertEquals(42, Progress.percent(42, 100));
        assertEquals(100, Progress.percent(100, 100));
    }

    @Test public void unknownSizeShowsNoPercent() {
        assertEquals(0, Progress.percent(5_000_000, -1));
        assertEquals(0, Progress.percent(5_000_000, 0));
    }

    @Test public void aOneByteFileIsWholeOnceDownloaded() {
        assertEquals(100, Progress.percent(1, 1));
        assertEquals(0, Progress.percent(5, 0));
    }
}
