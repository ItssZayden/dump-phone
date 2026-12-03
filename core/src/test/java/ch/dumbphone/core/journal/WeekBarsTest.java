package ch.dumbphone.core.journal;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class WeekBarsTest {
    @Test public void heightsAreSharesOfTheBusiestDay() {
        assertArrayEquals(new double[] {0, 0.5, 1, 0, 0, 0, 0.25},
                WeekBars.heights(new long[] {0, 60, 120, 0, 0, 0, 30}), 1e-9);
    }

    @Test public void theFirstDayCountsToo() {
        assertArrayEquals(new double[] {1, 0, 0, 0, 0, 0, 0.5},
                WeekBars.heights(new long[] {2, 0, 0, 0, 0, 0, 1}), 1e-9);
    }

    @Test public void aSingleSecondIsAFullBar() {
        assertArrayEquals(new double[] {1, 0, 0, 0, 0, 0, 0},
                WeekBars.heights(new long[] {1, 0, 0, 0, 0, 0, 0}), 1e-9);
    }

    @Test public void aSingleSecondOfReadingCounts() {
        assertEquals(WeekBars.Style.READ, WeekBars.style(2, 1));
    }

    @Test public void anEmptyWeekHasFlatBars() {
        assertArrayEquals(new double[7], WeekBars.heights(new long[7]), 1e-9);
    }

    @Test public void todayIsAlwaysTheLastBar() {
        assertEquals(WeekBars.Style.TODAY, WeekBars.style(6, 0));
        assertEquals(WeekBars.Style.READ, WeekBars.style(2, 10));
        assertEquals(WeekBars.Style.EMPTY, WeekBars.style(2, 0));
    }

    @Test public void streakTextReadsNaturally() {
        assertNull(WeekBars.streakText(0));
        assertEquals("1 jour de lecture", WeekBars.streakText(1));
        assertEquals("4 jours d'affilée", WeekBars.streakText(4));
    }
}
