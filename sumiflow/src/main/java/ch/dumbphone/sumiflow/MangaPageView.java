package ch.dumbphone.sumiflow;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

/** One manga page fitted to the screen. A double tap zooms in where it lands; a drag then moves around. */
final class MangaPageView extends View {
    private static final float ZOOM = 2.5f;

    interface Listener {
        void tap(float x, float width);
    }

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix = new Matrix();
    private final GestureDetector gestures;
    private Bitmap bitmap;
    private float zoom = 1;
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
                toggleZoom(e.getX(), e.getY());
                return true;
            }

            @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                pan(-dx, -dy);
                return true;
            }
        });
    }

    boolean isZoomed() {
        return zoom > 1;
    }

    /** Swipes turn the page while it is on screen, unless the reader is looking around a zoomed page. */
    boolean turnsPages() {
        return getParent() != null && !isZoomed();
    }

    /** A new page starts unzoomed. */
    void show(Bitmap page) {
        bitmap = page;
        zoomTo(1, 0, 0);
    }

    /** Zooms so that the point tapped stays under the finger. */
    private void toggleZoom(float x, float y) {
        if (isZoomed()) zoomTo(1, 0, 0); else zoomTo(ZOOM, (getWidth() / 2f - x) * (ZOOM - 1), (getHeight() / 2f - y) * (ZOOM - 1));
    }

    private void zoomTo(float level, float x, float y) {
        zoom = level;
        panX = x;
        panY = y;
        invalidate();
    }

    private void pan(float dx, float dy) {
        panX += dx;
        panY += dy;
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        return gestures.onTouchEvent(event) || true;
    }

    @Override protected void onDraw(Canvas canvas) {
        if (bitmap == null) return;
        float scale = Math.min(getWidth() / (float) bitmap.getWidth(), getHeight() / (float) bitmap.getHeight()) * zoom;
        float w = bitmap.getWidth() * scale, h = bitmap.getHeight() * scale;
        panX = clampPan(panX, w, getWidth());
        panY = clampPan(panY, h, getHeight());
        matrix.setScale(scale, scale);
        matrix.postTranslate((getWidth() - w) / 2 + panX, (getHeight() - h) / 2 + panY);
        canvas.drawBitmap(bitmap, matrix, paint);
    }

    /** The page never leaves an empty band on a side it could cover. */
    private static float clampPan(float pan, float size, float view) {
        float limit = Math.max(0, (size - view) / 2);
        return Math.max(-limit, Math.min(limit, pan));
    }
}
