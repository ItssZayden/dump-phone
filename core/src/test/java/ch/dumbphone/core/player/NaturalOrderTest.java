package ch.dumbphone.core.player;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class NaturalOrderTest {
    private static List<String> sorted(String... names) {
        List<String> list = Arrays.asList(names);
        Collections.sort(list, NaturalOrder.INSTANCE);
        return list;
    }

    @Test public void numbersCompareByValue() {
        assertEquals(Arrays.asList("ch_2.mp3", "ch_10.mp3"), sorted("ch_10.mp3", "ch_2.mp3"));
    }

    @Test public void zeroPaddedNumbersStayInOrder() {
        assertEquals(Arrays.asList("ch_01.mp3", "ch_02.mp3", "ch_10.mp3"), sorted("ch_10.mp3", "ch_02.mp3", "ch_01.mp3"));
    }

    @Test public void textComparesIgnoringCase() {
        assertEquals(Arrays.asList("a.mp3", "B.mp3"), sorted("B.mp3", "a.mp3"));
    }

    @Test public void shorterPrefixComesFirst() {
        assertEquals(Arrays.asList("ch", "ch1"), sorted("ch1", "ch"));
    }

    @Test public void comparisonWorksBothWays() {
        assertEquals(-1, Integer.signum(NaturalOrder.INSTANCE.compare("x2", "x10")));
        assertEquals(1, Integer.signum(NaturalOrder.INSTANCE.compare("x10", "x2")));
        assertEquals(-1, Integer.signum(NaturalOrder.INSTANCE.compare("ch", "ch1")));
        assertEquals(1, Integer.signum(NaturalOrder.INSTANCE.compare("ch1", "ch")));
    }

    @Test public void aDigitIsComparedAsACharacterAgainstALetter() {
        assertEquals(-1, Integer.signum(NaturalOrder.INSTANCE.compare("a1", "ab")));
    }

    @Test public void leadingZerosDoNotChangeTheValue() {
        assertEquals(0, NaturalOrder.INSTANCE.compare("x00", "x0"));
        assertEquals(0, NaturalOrder.INSTANCE.compare("x007", "x7"));
    }

    @Test public void equalNamesCompareEqual() {
        assertEquals(0, NaturalOrder.INSTANCE.compare("x_7", "x_7"));
    }
}
