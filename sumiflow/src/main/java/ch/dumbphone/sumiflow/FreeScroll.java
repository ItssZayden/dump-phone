package ch.dumbphone.sumiflow;

import android.os.Handler;
import android.os.Looper;
import android.webkit.WebView;

/**
 * The continuous mode's moves: the finger drags the chapter up and down, a fling throws it; once the chapter stops
 * moving, the reader is told, to take the page on screen as the place reached. A fling at the end of the chapter
 * does not move it: the reader turns to the next or the previous chapter instead.
 */
final class FreeScroll {
    private static final long WATCH_MS = 250;

    private final WebView web;
    private final Runnable stopped;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable check = this::check;
    private int lastY = -1;

    FreeScroll(WebView web, Runnable stopped) {
        this.web = web;
        this.stopped = stopped;
    }

    void drag(float dy) {
        web.scrollBy(0, Math.round(dy));
    }

    /** False at the end the fling goes toward (a fling up goes on down the text). */
    boolean fling(float vy) {
        if (!web.canScrollVertically(vy < 0 ? 1 : -1)) return false;
        web.flingScroll(0, Math.round(-vy));
        watch();
        return true;
    }

    /** After the finger is lifted: the chapter may still be moving. */
    void watch() {
        lastY = -1;
        handler.removeCallbacks(check);
        handler.postDelayed(check, WATCH_MS);
    }

    private void check() {
        int y = web.getScrollY();
        if (y == lastY) {
            stopped.run();
            return;
        }
        lastY = y;
        handler.postDelayed(check, WATCH_MS);
    }
}
