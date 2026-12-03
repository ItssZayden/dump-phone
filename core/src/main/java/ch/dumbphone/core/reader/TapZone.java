package ch.dumbphone.core.reader;

/** A tap on the left or right third turns the page; the middle opens the menu. Manga flips the sides. */
public enum TapZone {
    BACK, MENU, FORWARD;

    public static TapZone of(float x, float width, boolean rightToLeft) {
        if (x < width / 3) return rightToLeft ? FORWARD : BACK;
        if (x < width * 2 / 3) return MENU;
        return rightToLeft ? BACK : FORWARD;
    }
}
