package ch.dumbphone.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DaysTest {
    private static final int CET = 3600;

    @Test public void epochStartIsDayZero() {
        assertEquals(0, Days.localDay(0, 0));
    }

    @Test public void lastSecondOfFirstDay() {
        assertEquals(0, Days.localDay(86_399, 0));
    }

    @Test public void offsetMovesLateEveningToNextDay() {
        // 23:30 UTC is already 00:30 the next day in CET.
        assertEquals(1, Days.localDay(86_400 - 1800, CET));
    }

    @Test public void beforeEpochIsNegativeDay() {
        assertEquals(-1, Days.localDay(-1, 0));
    }

    @Test public void dailyPickCyclesThroughCount() {
        assertEquals(2, Days.pick(12, 5));
        assertEquals(0, Days.pick(10, 5));
    }

    @Test public void dailyPickHandlesNegativeDays() {
        assertEquals(4, Days.pick(-1, 5));
    }
}
