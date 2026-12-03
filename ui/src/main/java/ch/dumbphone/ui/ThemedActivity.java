package ch.dumbphone.ui;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.theme.ThemeChoice;

/**
 * Every screen extends this: it applies the shared theme, redraws itself when the theme changes,
 * and passes flings to {@link #onSwipe}.
 */
public abstract class ThemedActivity extends Activity {
    private ThemeChoice applied;
    private int[] exitAnimation;
    private GestureDetector flings;

    @Override protected void onCreate(Bundle state) {
        applied = ThemeStore.read();
        Palette.use(applied);
        super.onCreate(state);
        getWindow().setBackgroundDrawable(new ColorDrawable(Palette.BACKGROUND));
        // The theme's colour runs under the status bar instead of a black strip; content stays below it.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        flings = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                return a != null && onSwipe(Swipe.of(b.getX() - a.getX(), b.getY() - a.getY(), vx, vy));
            }
        });
    }

    /**
     * Keeps every screen's content clear of the see-through status bar. A wrapping frame takes the
     * status bar's height as its padding, so the screen keeps its own margins.
     */
    @Override public void setContentView(View view) {
        android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
        frame.setFitsSystemWindows(true);
        frame.addView(view);
        super.setContentView(frame);
    }

    @Override protected void onResume() {
        super.onResume();
        if (applied.equals(ThemeStore.read())) onShow(); else recreate();
    }

    /** Called each time the screen comes to the front with the current theme: refresh its content here. */
    protected void onShow() {
    }

    /** Return true when the screen acted on the fling. */
    protected boolean onSwipe(Swipe swipe) {
        return false;
    }

    /** Closes the screen when {@code swipe} is the one that leads back home. */
    protected boolean closeOn(Swipe swipe, Swipe back) {
        boolean closing = swipe == back;
        if (closing) finish();
        return closing;
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        flings.onTouchEvent(event);
        return super.dispatchTouchEvent(event);
    }

    /** Animation played when this screen closes; none by default. */
    protected void exitWith(int enterAnim, int exitAnim) {
        exitAnimation = new int[] {enterAnim, exitAnim};
    }

    @Override public void finish() {
        super.finish();
        if (exitAnimation != null) overridePendingTransition(exitAnimation[0], exitAnimation[1]);
    }
}
