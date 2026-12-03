package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/** A ring that fills clockwise from the top: grey track, accent arc. */
public final class RingView extends ProgressView {
    private final Paint track = stroke(Palette.TERTIARY);
    private final Paint fill = stroke(Palette.ACCENT);
    private final RectF rect = new RectF();

    public RingView(Context context) {
        super(context);
        float width = Ui.dp(context, 9);
        track.setStrokeWidth(width);
        fill.setStrokeWidth(width);
    }

    private static Paint stroke(int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(color);
        return paint;
    }

    @Override protected void onDraw(Canvas canvas) {
        float inset = track.getStrokeWidth() / 2;
        rect.set(inset, inset, getWidth() - inset, getHeight() - inset);
        canvas.drawOval(rect, track);
        if (progress > 0) canvas.drawArc(rect, -90, 360 * progress, false, fill);
    }
}
