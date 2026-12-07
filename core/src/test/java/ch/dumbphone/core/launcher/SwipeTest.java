package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SwipeTest {
    @Test public void fastUpwardFlingIsUp() {
        assertEquals(Swipe.UP, Swipe.of(10, -300, 50, -1200));
    }

    @Test public void fastFlingTowardsTheRightIsRight() {
        assertEquals(Swipe.RIGHT, Swipe.of(300, 20, 1200, 40));
    }

    @Test public void fastFlingTowardsTheLeftIsLeft() {
        assertEquals(Swipe.LEFT, Swipe.of(-300, 20, -1200, 40));
    }

    @Test public void slowMovesAreNotSwipes() {
        assertEquals(Swipe.NONE, Swipe.of(300, 0, 400, 0));
        assertEquals(Swipe.NONE, Swipe.of(0, -300, 0, -400));
    }

    @Test public void fastDownwardFlingIsDown() {
        assertEquals(Swipe.DOWN, Swipe.of(0, 300, 0, 1200));
        assertEquals(Swipe.DOWN, Swipe.of(0, 300, 0, Swipe.MIN_SPEED));
        assertEquals(Swipe.NONE, Swipe.of(0, 300, 0, 400));
    }

    @Test public void theLongerAxisWins() {
        assertEquals(Swipe.UP, Swipe.of(100, -300, 900, -1200));
        assertEquals(Swipe.RIGHT, Swipe.of(300, -100, 1200, -900));
    }

    @Test public void aPerfectDiagonalCountsAsVertical() {
        assertEquals(Swipe.UP, Swipe.of(300, -300, 1200, -1200));
    }

    @Test public void thresholdSpeedCounts() {
        assertEquals(Swipe.RIGHT, Swipe.of(300, 0, Swipe.MIN_SPEED, 0));
        assertEquals(Swipe.LEFT, Swipe.of(-300, 0, -Swipe.MIN_SPEED, 0));
        assertEquals(Swipe.UP, Swipe.of(0, -300, 0, -Swipe.MIN_SPEED));
    }

    @Test public void aMirrorSwapsLeftAndRightOnly() {
        assertEquals(Swipe.RIGHT, Swipe.LEFT.mirrored());
        assertEquals(Swipe.LEFT, Swipe.RIGHT.mirrored());
        assertEquals(Swipe.UP, Swipe.UP.mirrored());
        assertEquals(Swipe.DOWN, Swipe.DOWN.mirrored());
        assertEquals(Swipe.NONE, Swipe.NONE.mirrored());
    }
}
