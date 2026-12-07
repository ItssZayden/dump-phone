package ch.dumbphone.sumiflow;

import android.view.KeyEvent;
import android.view.WindowManager;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.reader.Frontlight;
import ch.dumbphone.ui.ThemedActivity;
import java.io.Closeable;

/**
 * What the book, manga and PDF screens share: taps on the sides, swipes and the volume keys turn the pages, a tap
 * in the middle opens the menu, the time spent on each page goes to the reading log for Onde's journal, SumiFlow's
 * own light is set on the window, and the open file is closed with the screen. Each screen sets {@link #store} and {@link #key}.
 */
abstract class ReaderActivity extends ThemedActivity {
    /** Built while the screen is made; its actions run only later. */
    protected final TurnControls controls =
            new TurnControls(this::previous, this::next, this::menu, forwardSwipe(), this::canTurn);
    private final ReadingClock clock = new ReadingClock();
    protected ReaderStore store;
    /** The book or series, as the store and the reading log name it. */
    protected String key;

    protected abstract void previous();

    protected abstract void next();

    /** A tap in the middle of the page. */
    protected abstract void menu();

    /** LEFT for books, RIGHT for manga read from right to left. */
    protected abstract Swipe forwardSwipe();

    /** Swipes and keys turn pages only while this holds: a book loaded, a page shown and not zoomed. */
    protected abstract boolean canTurn();

    /** The file to close with the screen; none by default. */
    protected Closeable opened() {
        return null;
    }

    /** Time on the page that just ends goes to the reading log; returns its seconds, 0 for a glance. */
    protected int logReading() {
        return clock.stop(key, store.progress(key));
    }

    @Override protected void onShow() {
        clock.restart();
        useLight(store.frontlight());
    }

    /** KOReader's « Éclairage »: kept for every book, set on this window only. */
    public void chooseLight() {
        FrontlightDialog.show(this, store.frontlight(), light -> {
            store.saveFrontlight(light);
            useLight(light);
        });
    }

    private void useLight(Frontlight light) {
        WindowManager.LayoutParams window = getWindow().getAttributes();
        window.screenBrightness = light.brightness();
        getWindow().setAttributes(window);
    }

    @Override protected void onPause() {
        logReading();
        super.onPause();
    }

    @Override protected boolean onSwipe(Swipe swipe) {
        return controls.swipe(swipe);
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        return controls.key(code) || super.onKeyDown(code, event);
    }

    @Override protected void onDestroy() {
        SumiFiles.close(opened());
        super.onDestroy();
    }
}
