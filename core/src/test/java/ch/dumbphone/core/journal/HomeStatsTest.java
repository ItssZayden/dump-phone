package ch.dumbphone.core.journal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class HomeStatsTest {
    private static final long DAY = 86_400;
    private static final long NOON_DAY_10 = 10 * DAY + 12 * 3600;
    private static final Book WALDEN = new Book(1, "Walden", "Thoreau", 100);

    private static JournalSummary summarize(PageRead... reads) {
        return ReadingJournal.summarize(Collections.singletonList(WALDEN), Arrays.asList(reads), NOON_DAY_10, 0);
    }

    private static PageRead read(long start, int seconds) {
        return new PageRead(WALDEN.id, 1, start, seconds);
    }

    @Test public void beforeAnyReadingTheFlameIsOutAndTheGoalEmpty() {
        HomeStats home = HomeStats.of(null, 20);
        assertFalse(home.lit);
        assertEquals("Pas de série", home.streak);
        assertEquals("0 / 20 min", home.today);
        assertEquals(0.0, home.goal, 1e-9);
    }

    @Test public void aSingleSecondReadTodayLightsTheFlame() {
        assertTrue(HomeStats.of(summarize(read(NOON_DAY_10 - 1, 1)), 20).lit);
    }

    @Test public void readingTodayLightsTheFlameAndFillsTheGoal() {
        HomeStats home = HomeStats.of(summarize(read(NOON_DAY_10 - 600, 600), read(NOON_DAY_10 - DAY, 300),
                read(NOON_DAY_10 - 2 * DAY, 300)), 20);
        assertTrue(home.lit);
        assertEquals("3 jours", home.streak);
        assertEquals("10 / 20 min", home.today);
        assertEquals(0.5, home.goal, 1e-9);
    }

    @Test public void aStreakKeptYesterdayWaitsForTodayWithTheFlameOut() {
        HomeStats home = HomeStats.of(summarize(read(NOON_DAY_10 - DAY, 300)), 20);
        assertFalse(home.lit);
        assertEquals("1 jour", home.streak);
        assertEquals("0 / 20 min", home.today);
    }

    @Test public void aLostStreakIsSaidPlainly() {
        HomeStats home = HomeStats.of(summarize(read(NOON_DAY_10 - 3 * DAY, 300)), 20);
        assertFalse(home.lit);
        assertEquals("Pas de série", home.streak);
    }

    @Test public void aReachedGoalIsSaid() {
        HomeStats home = HomeStats.of(summarize(read(NOON_DAY_10 - 1800, 1800)), 20);
        assertEquals("Objectif atteint", home.today);
        assertEquals(1.0, home.goal, 1e-9);
    }
}
