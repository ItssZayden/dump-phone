package ch.dumbphone.core.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class PositionTest {
    @Test public void equalPositionsShareAHash() {
        assertEquals(new Position(3, 500), new Position(3, 500));
        assertEquals(new Position(3, 500).hashCode(), new Position(3, 500).hashCode());
    }

    @Test public void chapterAndOffsetBothMatter() {
        assertNotEquals(new Position(1, 500), new Position(2, 500));
        assertNotEquals(new Position(1, 500), new Position(1, 600));
    }

    @Test public void aPositionIsNeverEqualToItsText() {
        assertNotEquals(new Position(1, 500), "1:500");
    }

    @Test public void itPrintsAsItIsStored() {
        assertEquals("1:500", new Position(1, 500).toString());
    }
}
