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

    @Test public void aDayIsWrittenAsItsDate() {
        assertEquals("1970-01-01", Days.date(0));
        assertEquals("1969-12-31", Days.date(-1));
        assertEquals("2000-02-29", Days.date(11_016));
        assertEquals("2000-03-01", Days.date(11_017));
        assertEquals("2026-12-06", Days.date(20_793));
        assertEquals("1999-12-31", Days.date(10_956));
        assertEquals("2100-02-28", Days.date(47_540));
        assertEquals("2100-03-01", Days.date(47_541));
        assertEquals("2401-01-01", Days.date(157_420));
    }

    @Test public void theNextTimeOfDayIsTodayWhenItIsStillToComeElseTomorrow() {
        long day = 20_793L * 86_400;
        // 10:00 in CET is 09:00 UTC; 20:00 in CET is 19:00 UTC
        assertEquals(day + 19 * 3600, Days.nextAt(day + 9 * 3600, CET, 20));
        assertEquals(day + 86_400 + 19 * 3600, Days.nextAt(day + 19 * 3600, CET, 20));
        assertEquals(day + 86_400 + 19 * 3600, Days.nextAt(day + 20 * 3600, CET, 20));
        assertEquals(day + 19 * 3600, Days.nextAt(day + 19 * 3600 - 1, CET, 20));
        assertEquals(day + 20 * 3600, Days.nextAt(day, 0, 20));
    }
}
