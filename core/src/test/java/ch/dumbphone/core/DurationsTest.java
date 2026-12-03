package ch.dumbphone.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DurationsTest {
    @Test public void underAMinuteReadsAsZeroMinutes() {
        assertEquals("0 min", Durations.human(59));
    }

    @Test public void minutesOnly() {
        assertEquals("42 min", Durations.human(42 * 60 + 30));
    }

    @Test public void hoursPadMinutes() {
        assertEquals("1 h 05", Durations.human(3600 + 5 * 60));
    }

    @Test public void sixtyMinutesIsAnHour() {
        assertEquals("1 h 00", Durations.human(3600));
    }

    @Test public void exactHours() {
        assertEquals("3 h 00", Durations.human(3 * 3600));
    }

    @Test public void clockUnderAnHour() {
        assertEquals("2:03", Durations.clock(123_000));
    }

    @Test public void clockOverAnHour() {
        assertEquals("1:02:03", Durations.clock(3_723_000));
    }

    @Test public void clockZero() {
        assertEquals("0:00", Durations.clock(0));
    }
}
