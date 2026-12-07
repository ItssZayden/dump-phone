package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/** A ring that empties as a countdown runs, the seconds left in its middle. Give it a square size of {@code sizeDp}. */
public final class RingView extends ProgressView {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private String middle = "";

    public RingView(Context context, int sizeDp) {
        super(context);
        float stroke = Ui.dp(context, 6);
        for (Paint paint : new Paint[] {track, fill}) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setStrokeCap(Paint.Cap.ROUND);
        }
        track.setColor(Palette.TERTIARY);
        fill.setColor(Palette.ACCENT);
        ink.setColor(Palette.LABEL);
        ink.setTypeface(Font.LIGHT.typeface(context));
        ink.setTextSize(Ui.dp(context, sizeDp * 0.36f));
        ink.setTextAlign(Paint.Align.CENTER);
    }

    /** How full the ring is, from 0 to 1, and the words in its middle. */
    public void show(double share, String text) {
        middle = text;
        setProgress(share);
    }

    @Override protected void onDraw(Canvas canvas) {
        float c = getWidth() / 2f, inset = track.getStrokeWidth();
        oval.set(inset, inset, getWidth() - inset, getHeight() - inset);
        canvas.drawArc(oval, 0, 360, false, track);
        canvas.drawArc(oval, -90, (float) (360 * progress), false, fill);
        Ui.drawCentred(canvas, middle, c, c, ink);
    }
}
