package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class QuoteSizeTest {
    @Test public void sizesGrowInOrder() {
        assertTrue(QuoteSize.PETITE.sp < QuoteSize.MOYENNE.sp);
        assertTrue(QuoteSize.MOYENNE.sp < QuoteSize.GRANDE.sp);
    }

    @Test public void storedNameReadsBack() {
        assertEquals(QuoteSize.GRANDE, QuoteSize.decode("GRANDE"));
    }

    @Test public void unknownOrMissingIsMedium() {
        assertEquals(QuoteSize.MOYENNE, QuoteSize.decode(null));
        assertEquals(QuoteSize.MOYENNE, QuoteSize.decode("ENORME"));
    }
}
