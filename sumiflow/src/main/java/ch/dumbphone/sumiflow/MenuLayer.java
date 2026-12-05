package ch.dumbphone.sumiflow;

import android.content.Context;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import ch.dumbphone.core.launcher.Swipe;

/**
 * The whole screen under KOReader's menus: the top menu at the top, the bottom menu at the bottom, one or both. A
 * tap anywhere else closes them, without turning the page. A swipe goes to the menu where the finger went down.
 */
final class MenuLayer extends FrameLayout {
    /** What a menu does with a swipe on it; true when it used it. */
    interface Swipes {
        boolean swiped(Swipe swipe);
    }

    /** A menu on the layer, and what it does with a swipe. */
    private static final class Placed {
        final View view;
        final Swipes swipes;

        Placed(View view, Swipes swipes) {
            this.view = view;
            this.swipes = swipes;
        }
    }

    private final GestureDetector flings;
    private Placed top;
    private Placed bottom;
    private Swipes target;

    MenuLayer(Context context, Runnable outside) {
        super(context);
        setOnClickListener(v -> outside.run());
        flings = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                return a != null && target != null
                        && target.swiped(Swipe.of(b.getX() - a.getX(), b.getY() - a.getY(), vx, vy));
            }
        });
    }

    void top(View menu, Swipes swipes) {
        top = place(menu, swipes, Gravity.TOP);
    }

    void bottom(View menu, Swipes swipes) {
        bottom = place(menu, swipes, Gravity.BOTTOM);
    }

    private Placed place(View menu, Swipes swipes, int gravity) {
        addView(menu, new LayoutParams(-1, -2, gravity));
        return new Placed(menu, swipes);
    }

    /** A swipe also ends with the finger up: that "up" must not tap the entry under it. */
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        aim(event);
        if (flings.onTouchEvent(event) && event.getActionMasked() == MotionEvent.ACTION_UP) {
            event.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(event);
            return true;
        }
        return super.dispatchTouchEvent(event);
    }

    /** A finger going down picks the menu its swipe goes to. */
    private void aim(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) target = under(event.getY());
    }

    private Swipes under(float y) {
        if (holds(top, y)) return top.swipes;
        return holds(bottom, y) ? bottom.swipes : null;
    }

    private static boolean holds(Placed menu, float y) {
        return menu != null && within(y, menu.view.getTop(), menu.view.getBottom());
    }

    private static boolean within(float y, int from, int to) {
        return y >= from && y < to;
    }
}
