package ch.dumbphone.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/** Thin track with a white knob; reports where the finger let go, from 0 to 1. */
final class Scrubber extends View {
    interface Listener {
        void onSeek(float fraction);
    }

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private Listener listener;
    private float fraction;
    private boolean dragging;

    Scrubber(Context context) {
        super(context);
        track.setColor(Palette.TERTIARY);
        fill.setColor(Palette.ACCENT);
        knob.setColor(Palette.LABEL);
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    /** Ignored while the finger is on the knob, so playback updates do not fight the drag. */
    void show(float value) {
        if (dragging) return;
        fraction = value;
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(getContext(), 28));
    }

    @Override protected void onDraw(Canvas canvas) {
        float radius = Ui.dp(getContext(), 7), line = Ui.dp(getContext(), 2);
        float cy = getHeight() / 2f, left = radius, right = getWidth() - radius;
        float x = left + (right - left) * fraction;
        rect.set(left, cy - line, right, cy + line);
        canvas.drawRoundRect(rect, line, line, track);
        rect.set(left, cy - line, x, cy + line);
        canvas.drawRoundRect(rect, line, line, fill);
        canvas.drawCircle(x, cy, dragging ? radius * 1.3f : radius, knob);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float radius = Ui.dp(getContext(), 7);
        fraction = Math.max(0, Math.min(1, (e.getX() - radius) / (getWidth() - 2 * radius)));
        dragging = isHeld(e.getAction());
        if (e.getAction() == MotionEvent.ACTION_UP) listener.onSeek(fraction);
        invalidate();
        return true;
    }

    private static boolean isHeld(int action) {
        return action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL;
    }
}
