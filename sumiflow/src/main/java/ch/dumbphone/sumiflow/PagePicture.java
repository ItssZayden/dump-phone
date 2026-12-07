package ch.dumbphone.sumiflow;

import android.graphics.Bitmap;
import ch.dumbphone.core.reader.PageCrop;

/**
 * A manga page ready to draw: decoded about as large as it is shown, its white margins cut off when asked, and
 * whether it is blank. The ink is looked for on a small copy, so it takes little time and memory.
 */
final class PagePicture {
    private static final int PROBE_PX = 180;

    /** Null when the page cannot be read. */
    final Bitmap bitmap;
    final boolean blank;

    private PagePicture(Bitmap bitmap, boolean blank) {
        this.bitmap = bitmap;
        this.blank = blank;
    }

    /** A blank page is passed over only when the reader asked for it. */
    boolean skipped(boolean skipBlank) {
        return skipBlank && blank;
    }

    static PagePicture load(PageSource source, int index, int shownPx, boolean crop) {
        Bitmap full = PageDecoder.decode(source, index, shownPx);
        return full == null ? new PagePicture(null, false) : looked(full, crop);
    }

    private static PagePicture looked(Bitmap full, boolean crop) {
        int w = PROBE_PX, h = Math.max(1, full.getHeight() * PROBE_PX / full.getWidth());
        Bitmap probe = Bitmap.createScaledBitmap(full, w, h, true);
        int[] pixels = new int[w * h];
        probe.getPixels(pixels, 0, w, 0, 0, w, h);
        probe.recycle();
        float[] ink = PageCrop.share(PageCrop.content(pixels, w, h), w, h);
        return new PagePicture(crop ? cut(full, ink) : full, PageCrop.blank(pixels, w, h));
    }

    /** The part of the page with ink, as shares of its width and height. */
    private static Bitmap cut(Bitmap full, float[] ink) {
        int x = (int) (ink[0] * full.getWidth()), y = (int) (ink[1] * full.getHeight());
        int w = Math.max(1, (int) (ink[2] * full.getWidth()) - x), h = Math.max(1, (int) (ink[3] * full.getHeight()) - y);
        return Bitmap.createBitmap(full, x, y, Math.min(w, full.getWidth() - x), Math.min(h, full.getHeight() - y));
    }
}
