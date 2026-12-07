package ch.dumbphone.core.theme;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TintTest {
    @Test public void noneOfTheSecondColourKeepsTheFirst() {
        assertEquals(0xFF102030, Tint.mix(0xFF102030, 0xFFFFFFFF, 0));
    }

    @Test public void allOfTheSecondColourGivesTheSecond() {
        assertEquals(0xFFFFFFFF, Tint.mix(0xFF102030, 0xFFFFFFFF, 1));
    }

    @Test public void halfWayMixesEachChannelAndRounds() {
        assertEquals(0xFF808080, Tint.mix(0xFF000000, 0xFFFFFFFF, 0.5));
        assertEquals(0xFF0A1428, Tint.mix(0xFF000000, 0xFF142850, 0.5));
    }

    @Test public void theResultIsAlwaysOpaque() {
        assertEquals(0xFF000000, Tint.mix(0x00000000, 0x00000000, 0.5) | 0xFF000000);
        assertEquals(0xFF000000, Tint.mix(0x00000000, 0x00000000, 0.5));
    }
}
