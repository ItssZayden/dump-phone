package ch.dumbphone.core.menu;

/** KOReader's « Activation du menu »: the top menu opens with a tap, a swipe down, or both; never with neither. */
public final class MenuActivation {
    public static final MenuActivation BOTH = new MenuActivation(true, true);

    public final boolean tap;
    public final boolean swipe;

    private MenuActivation(boolean tap, boolean swipe) {
        this.tap = tap;
        this.swipe = swipe;
    }

    /** Neither, as kept by mistake, gives both. */
    public static MenuActivation of(boolean tap, boolean swipe) {
        return tap || swipe ? new MenuActivation(tap, swipe) : BOTH;
    }

    /** Taps on or off; off only while swipes are on. */
    public MenuActivation toggleTap() {
        return of(!tap || !swipe, swipe);
    }

    /** Swipes on or off; off only while taps are on. */
    public MenuActivation toggleSwipe() {
        return of(tap, !swipe || !tap);
    }
}
