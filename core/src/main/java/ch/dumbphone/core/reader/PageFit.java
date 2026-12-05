package ch.dumbphone.core.reader;

/** How the inked part of a page is drawn: as large as the screen allows, the whole of it in view. */
public final class PageFit {
    /** Screen pixels per point of the page. */
    public final float scale;
    /** Where the part starts on the page, in screen pixels. */
    public final float left;
    public final float top;
    /** Its size on screen. */
    public final int width;
    public final int height;

    private PageFit(float scale, float left, float top, int width, int height) {
        this.scale = scale;
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
    }

    /** {@code share} is the part as shares of the page's width and height, the page being given in points. */
    public static PageFit of(float[] share, float pageWidth, float pageHeight, int screenWidth, int screenHeight) {
        float w = (share[2] - share[0]) * pageWidth, h = (share[3] - share[1]) * pageHeight;
        float scale = Math.min(screenWidth / w, screenHeight / h);
        return new PageFit(scale, share[0] * pageWidth * scale, share[1] * pageHeight * scale,
                Math.round(w * scale), Math.round(h * scale));
    }
}
