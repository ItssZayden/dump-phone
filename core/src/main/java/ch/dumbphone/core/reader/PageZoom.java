package ch.dumbphone.core.reader;

/**
 * The arithmetic of a zoomed manga page. The pan is how far the page's centre is from the screen's, on one axis;
 * the zoom is 1 when the whole page fits the screen.
 */
public final class PageZoom {
    public static final float MIN = 1;
    public static final float MAX = 4;
    /** Where a double tap goes. */
    public static final float DOUBLE_TAP = 2.5f;

    private PageZoom() {}

    public static float clamp(float zoom) {
        return Math.max(MIN, Math.min(MAX, zoom));
    }

    /** The pan after zooming from {@code from} to {@code to}, so that the point under {@code focus} stays there. */
    public static float pan(float pan, float focus, float centre, float from, float to) {
        float fromCentre = focus - centre;
        return fromCentre - (fromCentre - pan) * to / from;
    }

    /** The page, {@code size} long on a screen {@code view} long, never leaves an empty band on a side it could cover. */
    public static float limit(float pan, float size, float view) {
        float limit = Math.max(0, (size - view) / 2);
        return Math.max(-limit, Math.min(limit, pan));
    }
}
