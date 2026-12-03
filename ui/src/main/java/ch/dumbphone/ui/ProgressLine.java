package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/** A thin rounded progress bar: grey track, red fill. */
public final class ProgressLine extends ProgressView {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public ProgressLine(Context context) {
        super(context);
        track.setColor(Palette.TERTIARY);
        fill.setColor(Palette.ACCENT);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(getContext(), 4));
    }

    @Override protected void onDraw(Canvas canvas) {
        float h = getHeight(), r = h / 2;
        rect.set(0, 0, getWidth(), h);
        canvas.drawRoundRect(rect, r, r, track);
        if (progress <= 0) return;
        rect.set(0, 0, Math.max(h, getWidth() * progress), h);
        canvas.drawRoundRect(rect, r, r, fill);
    }
}
