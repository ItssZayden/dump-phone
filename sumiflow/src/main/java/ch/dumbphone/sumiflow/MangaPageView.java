package ch.dumbphone.sumiflow;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import ch.dumbphone.core.reader.PageZoom;

/**
 * One page fitted to the screen, as Google Play Books shows a manga page. A double tap zooms in where it lands, or
 * back out; two fingers pinch to zoom in or out; one finger then moves around. A new page starts unzoomed.
 */
final class MangaPageView extends View {
    interface Listener {
        void tap(float x, float width);
    }

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix = new Matrix();
    private final GestureDetector gestures;
    private final ScaleGestureDetector pinch;
    private Bitmap bitmap;
    private Runnable onZoomIn = () -> { };
    private float zoom = PageZoom.MIN;
    private float panX;
    private float panY;

    MangaPageView(Context context, final Listener listener) {
        super(context);
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                if (!isZoomed()) listener.tap(e.getX(), getWidth());
                return true;
            }

            @Override public boolean onDoubleTap(MotionEvent e) {
                zoomAt(isZoomed() ? PageZoom.MIN : PageZoom.DOUBLE_TAP, e.getX(), e.getY());
                return true;
            }

            @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                pan(-dx, -dy);
                return true;
            }
        });
        pinch = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoomAt(PageZoom.clamp(zoom * d.getScaleFactor()), d.getFocusX(), d.getFocusY());
                return true;
            }
        });
    }

    boolean isZoomed() {
        return zoom > PageZoom.MIN;
    }

    /** Swipes turn the page while it is on screen, unless the reader is looking around a zoomed page. */
    boolean turnsPages() {
        return getParent() != null && !isZoomed();
    }

    /** Run each time the reader zooms in from the whole page: the place to ask for a sharper picture of it. */
    void setOnZoomIn(Runnable action) {
        onZoomIn = action;
    }

    /** The same page drawn larger: it takes the place of the one shown, the zoom stays as it is. */
    void sharpen(Bitmap larger) {
        bitmap = larger;
        invalidate();
    }

    /** A new page starts unzoomed. */
    void show(Bitmap page) {
        bitmap = page;
        zoom = PageZoom.MIN;
        panX = 0;
        panY = 0;
        invalidate();
    }

    /** Zooms so that the point under the finger stays under it. */
    private void zoomAt(float level, float x, float y) {
        boolean zoomingIn = !isZoomed() && level > PageZoom.MIN;
        panX = PageZoom.pan(panX, x, getWidth() / 2f, zoom, level);
        panY = PageZoom.pan(panY, y, getHeight() / 2f, zoom, level);
        zoom = level;
        invalidate();
        if (zoomingIn) onZoomIn.run();
    }

    private void pan(float dx, float dy) {
        panX += dx;
        panY += dy;
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        pinch.onTouchEvent(event);
        if (!pinch.isInProgress()) gestures.onTouchEvent(event);
        return true;
    }

    @Override protected void onDraw(Canvas canvas) {
        if (bitmap == null) return;
        float scale = Math.min(getWidth() / (float) bitmap.getWidth(), getHeight() / (float) bitmap.getHeight()) * zoom;
        float w = bitmap.getWidth() * scale, h = bitmap.getHeight() * scale;
        panX = PageZoom.limit(panX, w, getWidth());
        panY = PageZoom.limit(panY, h, getHeight());
        matrix.setScale(scale, scale);
        matrix.postTranslate((getWidth() - w) / 2 + panX, (getHeight() - h) / 2 + panY);
        canvas.drawBitmap(bitmap, matrix, paint);
    }
}
