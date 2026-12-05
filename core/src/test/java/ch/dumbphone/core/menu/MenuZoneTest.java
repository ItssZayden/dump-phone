package ch.dumbphone.core.menu;

import static org.junit.Assert.assertEquals;

import ch.dumbphone.core.launcher.Swipe;
import org.junit.Test;

public class MenuZoneTest {
    private static final float W = 800;
    private static final float H = 1600;

    @Test public void theTopEighthOfTheWholeWidthOpensTheMenu() {
        assertEquals(MenuZone.MENU, MenuZone.of(0, 0, W, H));
        assertEquals(MenuZone.MENU, MenuZone.of(50, 199, W, H));
        assertEquals(MenuZone.NONE, MenuZone.of(50, 200, W, H));
    }

    @Test public void theMiddleHalfOpensItDownToAFifth() {
        assertEquals(MenuZone.MENU, MenuZone.of(200, 319, W, H));
        assertEquals(MenuZone.MENU, MenuZone.of(599, 319, W, H));
        assertEquals(MenuZone.NONE, MenuZone.of(200, 320, W, H));
        assertEquals(MenuZone.NONE, MenuZone.of(199, 250, W, H));
        assertEquals(MenuZone.NONE, MenuZone.of(600, 250, W, H));
    }

    @Test public void theTopRightCornerTogglesTheBookmark() {
        assertEquals(MenuZone.BOOKMARK, MenuZone.of(700, 0, W, H));
        assertEquals(MenuZone.BOOKMARK, MenuZone.of(799, 199, W, H));
        assertEquals(MenuZone.MENU, MenuZone.of(699, 199, W, H));
    }

    @Test public void theLeftThirdOpensTheFirstTabTheRightThirdTheLastTheMiddleTheLastUsed() {
        assertEquals(0, MenuZone.tab(100, W, 3, 7));
        assertEquals(6, MenuZone.tab(700, W, 3, 7));
        assertEquals(3, MenuZone.tab(400, W, 3, 7));
    }

    @Test public void theThirdsEndExactlyOnTheirLinesAndTheFirstTabCanBeTheOneKept() {
        assertEquals(3, MenuZone.tab(200, 600, 3, 7));
        assertEquals(3, MenuZone.tab(400, 600, 3, 7));
        assertEquals(0, MenuZone.tab(300, 600, 0, 7));
        assertEquals(0, MenuZone.tab(300, 600, 7, 7));
    }

    @Test public void aTabKeptFromBeforeThatNoLongerExistsGivesTheFirst() {
        assertEquals(0, MenuZone.tab(400, W, 9, 7));
        assertEquals(0, MenuZone.tab(400, W, -1, 7));
    }

    @Test public void withTapsTurnedOffNothingOpens() {
        assertEquals(MenuZone.NONE, MenuZone.of(0, 0, W, H, false));
        assertEquals(MenuZone.NONE, MenuZone.of(700, 0, W, H, false));
        assertEquals(MenuZone.MENU, MenuZone.of(0, 0, W, H, true));
    }

    @Test public void aSwipeDownFromTheTopEighthOpensTheMenuWhenSwipesAreOn() {
        assertEquals(true, MenuZone.swipeOpens(199, H, Swipe.DOWN, true));
        assertEquals(false, MenuZone.swipeOpens(200, H, Swipe.DOWN, true));
        assertEquals(false, MenuZone.swipeOpens(10, H, Swipe.LEFT, true));
        assertEquals(false, MenuZone.swipeOpens(10, H, Swipe.DOWN, false));
    }

    @Test public void theBottomEighthAndTheMiddleHalfUpToAFifthOpenTheBottomMenu() {
        assertEquals(MenuZone.CONFIG, MenuZone.of(0, 1400, W, H));
        assertEquals(MenuZone.CONFIG, MenuZone.of(799, 1599, W, H));
        assertEquals(MenuZone.NONE, MenuZone.of(50, 1399, W, H));
        assertEquals(MenuZone.CONFIG, MenuZone.of(200, 1280, W, H));
        assertEquals(MenuZone.CONFIG, MenuZone.of(599, 1280, W, H));
        assertEquals(MenuZone.NONE, MenuZone.of(200, 1279, W, H));
        assertEquals(MenuZone.NONE, MenuZone.of(600, 1300, W, H));
        assertEquals(MenuZone.NONE, MenuZone.of(0, 1500, W, H, false));
    }

    @Test public void aSwipeUpFromTheBottomEighthOpensTheBottomMenu() {
        assertEquals(true, MenuZone.swipeOpensConfig(1400, H, Swipe.UP, true));
        assertEquals(false, MenuZone.swipeOpensConfig(1399, H, Swipe.UP, true));
        assertEquals(false, MenuZone.swipeOpensConfig(1500, H, Swipe.DOWN, true));
        assertEquals(false, MenuZone.swipeOpensConfig(1500, H, Swipe.UP, false));
        assertEquals(MenuZone.MENU, MenuZone.ofSwipe(10, H, Swipe.DOWN, true));
        assertEquals(MenuZone.CONFIG, MenuZone.ofSwipe(1500, H, Swipe.UP, true));
        assertEquals(MenuZone.NONE, MenuZone.ofSwipe(800, H, Swipe.UP, true));
        assertEquals(MenuZone.NONE, MenuZone.ofSwipe(10, H, Swipe.DOWN, false));
    }

    @Test public void theMenuOpensWithATapASwipeOrBothButNeverWithNeither() {
        MenuActivation both = MenuActivation.BOTH;
        assertEquals(true, both.tap);
        assertEquals(true, both.swipe);
        MenuActivation swipeOnly = both.toggleTap();
        assertEquals(false, swipeOnly.tap);
        assertEquals(true, swipeOnly.swipe);
        assertEquals(true, swipeOnly.toggleSwipe().swipe); // the last way left stays on
        assertEquals(true, swipeOnly.toggleTap().tap);
        MenuActivation tapOnly = both.toggleSwipe();
        assertEquals(false, tapOnly.swipe);
        assertEquals(true, tapOnly.toggleTap().tap);
        assertEquals(true, tapOnly.toggleSwipe().swipe);
        assertEquals(true, MenuActivation.of(false, false).tap); // neither, kept from before: both again
        assertEquals(true, MenuActivation.of(false, false).swipe);
        assertEquals(false, MenuActivation.of(false, true).tap);
    }
}
