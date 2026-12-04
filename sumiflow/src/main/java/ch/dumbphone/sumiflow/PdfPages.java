package ch.dumbphone.sumiflow;

import android.graphics.Bitmap;
import android.graphics.Color;
import ch.dumbphone.core.reader.PageCrop;
import ch.dumbphone.core.reader.PageFit;
import com.artifex.mupdf.fitz.Document;
import com.artifex.mupdf.fitz.Matrix;
import com.artifex.mupdf.fitz.Page;
import com.artifex.mupdf.fitz.Rect;
import com.artifex.mupdf.fitz.android.AndroidDrawDevice;
import java.io.Closeable;
import java.io.File;

/**
 * A PDF opened with MuPDF. On first opening, a few pages are drawn small to find where the ink is; then every page
 * is drawn without the margins they all share, as large as the screen allows. MuPDF draws one page at a time.
 */
final class PdfPages implements Closeable {
    /** Wide enough to see the margins, small enough to take a few milliseconds. */
    private static final int PREVIEW_WIDTH = 135;

    private final Document document;
    final int count;
    /** The part of a page kept, as shares of its width and height. */
    final float[] crop;

    private PdfPages(Document document, float[] knownCrop) {
        this.document = document;
        this.count = document.countPages();
        this.crop = knownCrop != null ? knownCrop : crop(document, count);
    }

    /** Null when the file cannot be read; the crop is looked for unless it is known from an earlier opening. */
    static PdfPages open(File file, float[] knownCrop) {
        try {
            return new PdfPages(Document.openDocument(file.getPath()), knownCrop);
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    private static float[] crop(Document document, int count) {
        float[] kept = {1, 1, 0, 0};
        for (int index : PageCrop.samples(count)) kept = PageCrop.union(kept, ink(document.loadPage(index)));
        return kept;
    }

    private static float[] ink(Page page) {
        try {
            Rect bounds = page.getBounds();
            Bitmap preview = AndroidDrawDevice.drawPage(page, new Matrix(PREVIEW_WIDTH / (bounds.x1 - bounds.x0)));
            int w = preview.getWidth(), h = preview.getHeight();
            int[] pixels = new int[w * h];
            preview.getPixels(pixels, 0, w, 0, 0, w, h);
            preview.recycle();
            return PageCrop.share(PageCrop.content(pixels, w, h), w, h);
        } finally {
            page.destroy();
        }
    }

    /** A blank page when this one cannot be drawn. */
    synchronized Bitmap draw(int index, int screenWidth, int screenHeight) {
        try {
            return drawn(document.loadPage(index), screenWidth, screenHeight);
        } catch (RuntimeException unreadable) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.RGB_565);
        }
    }

    private Bitmap drawn(Page page, int screenWidth, int screenHeight) {
        try {
            Rect bounds = page.getBounds();
            return inked(page, bounds, PageFit.of(crop, bounds.x1 - bounds.x0, bounds.y1 - bounds.y0, screenWidth, screenHeight));
        } finally {
            page.destroy();
        }
    }

    /** Only the kept part is drawn: the bitmap's corner sits at the part's corner on the scaled page. */
    private static Bitmap inked(Page page, Rect bounds, PageFit fit) {
        Bitmap bitmap = Bitmap.createBitmap(fit.width, fit.height, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);
        AndroidDrawDevice device = new AndroidDrawDevice(bitmap,
                Math.round(bounds.x0 * fit.scale + fit.left), Math.round(bounds.y0 * fit.scale + fit.top));
        page.run(device, new Matrix(fit.scale));
        device.close();
        device.destroy();
        return bitmap;
    }

    @Override public synchronized void close() {
        document.destroy();
    }
}
