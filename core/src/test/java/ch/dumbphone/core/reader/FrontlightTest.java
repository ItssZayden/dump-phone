package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FrontlightTest {
    @Test public void atFirstTheSystemDecides() {
        Frontlight light = Frontlight.decode(null);
        assertTrue(light.isSystem());
        assertEquals(-1f, light.brightness(), 0);
        assertEquals("Système", light.label());
    }

    @Test public void aChosenLightGoesFromOneToAHundredPercent() {
        assertEquals(1, Frontlight.of(-5).percent);
        assertEquals(1, Frontlight.of(0).percent);
        assertEquals(100, Frontlight.of(250).percent);
        assertEquals(0.42f, Frontlight.of(42).brightness(), 1e-6);
        assertEquals("42 %", Frontlight.of(42).label());
        assertFalse(Frontlight.of(1).isSystem());
    }

    @Test public void theDarkestLightStillLetsThePageBeSeen() {
        assertEquals(0.01f, Frontlight.of(1).brightness(), 1e-6);
    }

    @Test public void plusAndMinusMoveByOneStepAndStopAtTheEnds() {
        assertEquals(43, Frontlight.of(42).plus().percent);
        assertEquals(41, Frontlight.of(42).minus().percent);
        assertEquals(100, Frontlight.of(100).plus().percent);
        assertEquals(1, Frontlight.of(1).minus().percent);
        assertEquals(1, Frontlight.MIN.percent);
        assertEquals(100, Frontlight.MAX.percent);
    }

    @Test public void fromTheSystemPlusAndMinusStartHalfWay() {
        assertEquals(51, Frontlight.SYSTEM.plus().percent);
        assertEquals(49, Frontlight.SYSTEM.minus().percent);
    }

    @Test public void itIsKeptAsItsPercentAndAnythingElseIsTheSystem() {
        assertEquals("42", Frontlight.of(42).encode());
        assertEquals("0", Frontlight.SYSTEM.encode());
        assertEquals(42, Frontlight.decode("42").percent);
        assertTrue(Frontlight.decode("x").isSystem());
        assertTrue(Frontlight.decode("0").isSystem());
        assertTrue(Frontlight.decode("-3").isSystem());
        assertTrue(Frontlight.decode("101").isSystem());
        assertEquals(100, Frontlight.decode("100").percent);
        assertEquals(1, Frontlight.decode("1").percent);
    }

    @Test public void theOldLightStepOfTheBookSettingsIsTakenOver() {
        assertTrue(Frontlight.fromComfort(null).isSystem());
        assertTrue(Frontlight.fromComfort("1 0 2 0").isSystem());
        assertEquals(5, Frontlight.fromComfort("0 1 0 0").percent);
        assertEquals(100, Frontlight.fromComfort("0 6 0 0").percent);
        assertTrue(Frontlight.fromComfort("0 7 0 0").isSystem());
        assertTrue(Frontlight.fromComfort("0 -1 0 0").isSystem());
        assertTrue(Frontlight.fromComfort("0 x 0 0").isSystem());
        assertTrue(Frontlight.fromComfort("0 2").isSystem());
        assertTrue(Frontlight.fromComfort("1 2 0").isSystem());
    }
}
