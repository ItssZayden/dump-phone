package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/** A thin rounded progress bar: grey track, red fill; marks, if any, cut it where each part starts. */
public final class ProgressLine extends ProgressView {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cut = new Paint();
    private final RectF rect = new RectF();
    private double[] marks = new double[0];

    public ProgressLine(Context context) {
        super(context);
        track.setColor(Palette.TERTIARY);
        fill.setColor(Palette.ACCENT);
        cut.setColor(Palette.BACKGROUND);
        cut.setStrokeWidth(Ui.dp(context, 2));
    }

    /** Where each part starts, from 0 to 1: a chapter of a book. */
    public void setMarks(double[] starts) {
        marks = starts;
        invalidate();
    }

    /** Other colours, e.g. on a dark card. */
    public void setColors(int trackColor, int fillColor) {
        track.setColor(trackColor);
        fill.setColor(fillColor);
        invalidate();
    }

    /** The colour of the cuts: the colour behind the line. */
    public void setCut(int color) {
        cut.setColor(color);
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(getContext(), 4));
    }

    @Override protected void onDraw(Canvas canvas) {
        float h = getHeight(), r = h / 2;
        rect.set(0, 0, getWidth(), h);
        canvas.drawRoundRect(rect, r, r, track);
        rect.set(0, 0, Math.max(h, getWidth() * progress), h);
        if (progress > 0) canvas.drawRoundRect(rect, r, r, fill);
        for (double mark : marks) canvas.drawLine((float) (getWidth() * mark), 0, (float) (getWidth() * mark), h, cut);
    }
}
