package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class PinsTest {
    @Test public void togglingAnUnpinnedAppAppendsIt() {
        assertEquals(Arrays.asList("a", "b"), Pins.toggle(Collections.singletonList("a"), "b"));
    }

    @Test public void togglingAPinnedAppRemovesIt() {
        assertEquals(Collections.singletonList("b"), Pins.toggle(Arrays.asList("a", "b"), "a"));
    }

    @Test public void togglingWhenFullKeepsTheList() {
        List<String> full = Arrays.asList("a", "b", "c", "d", "e");
        assertEquals(full, Pins.toggle(full, "f"));
    }

    @Test public void pinningOneMoreThanFiveOverflows() {
        List<String> full = Arrays.asList("a", "b", "c", "d", "e");
        org.junit.Assert.assertTrue(Pins.wouldOverflow(full, "f"));
        org.junit.Assert.assertFalse(Pins.wouldOverflow(full, "a"));
        org.junit.Assert.assertFalse(Pins.wouldOverflow(Collections.singletonList("a"), "b"));
    }

    @Test public void encodedPinsAreOnePerLine() {
        assertEquals("a\nb", Pins.encode(Arrays.asList("a", "b")));
    }

    @Test public void encodeAndDecodeRoundTrip() {
        List<String> keys = Arrays.asList("org.koreader/Main", "de.antenna/Main");
        assertEquals(keys, Pins.decode(Pins.encode(keys)));
    }

    @Test public void decodeOfNothingIsEmpty() {
        assertEquals(Collections.<String>emptyList(), Pins.decode(""));
        assertEquals(Collections.<String>emptyList(), Pins.decode(null));
    }
}
