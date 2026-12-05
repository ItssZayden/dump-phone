package ch.dumbphone.core.menu;

import ch.dumbphone.core.launcher.Swipe;

/**
 * Where a tap on the page opens KOReader's top menu: the top eighth of the screen, and the middle half down to a
 * fifth; the top right corner toggles the page's bookmark instead. The bottom menu ("CONFIG") opens the same way
 * from the bottom: the bottom eighth, and the middle half up to a fifth. The tab it opens on depends on where the finger
 * was: the first tab on the left third, the last on the right third, the one used last in the middle.
 */
public enum MenuZone {
    NONE, MENU, BOOKMARK, CONFIG;

    public static MenuZone of(float x, float y, float width, float height) {
        boolean top = y < height / 8;
        if (top && x >= width * 7 / 8) return BOOKMARK;
        if (top || inMiddleHalf(x, width) && y < height / 5) return MENU;
        if (y >= height * 7 / 8 || inMiddleHalf(x, width) && y >= height * 4 / 5) return CONFIG;
        return NONE;
    }

    /** As {@link #of(float, float, float, float)}, or nothing when the menu does not open with a tap. */
    public static MenuZone of(float x, float y, float width, float height, boolean byTap) {
        return byTap ? of(x, y, width, height) : NONE;
    }

    /** A swipe down that starts in the top eighth opens the menu, when the menu opens with a swipe. */
    public static boolean swipeOpens(float startY, float height, Swipe swipe, boolean bySwipe) {
        return bySwipe && swipe == Swipe.DOWN && startY < height / 8;
    }

    /** A swipe up that starts in the bottom eighth opens the bottom menu, when the menus open with a swipe. */
    public static boolean swipeOpensConfig(float startY, float height, Swipe swipe, boolean bySwipe) {
        return bySwipe && swipe == Swipe.UP && startY >= height * 7 / 8;
    }

    /** The menu a swipe opens: the top one (MENU), the bottom one (CONFIG), or none. */
    public static MenuZone ofSwipe(float startY, float height, Swipe swipe, boolean bySwipe) {
        if (swipeOpens(startY, height, swipe, bySwipe)) return MENU;
        return swipeOpensConfig(startY, height, swipe, bySwipe) ? CONFIG : NONE;
    }

    private static boolean inMiddleHalf(float x, float width) {
        return x >= width / 4 && x < width * 3 / 4;
    }

    /** The tab to open for a tap at {@code x}; {@code last} is the tab used last, of {@code count}. */
    public static int tab(float x, float width, int last, int count) {
        if (x < width / 3) return 0;
        if (x > width * 2 / 3) return count - 1;
        return last < count ? Math.max(last, 0) : 0;
    }
}
