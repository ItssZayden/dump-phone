package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** A thin chevron pointing up, drawn by hand: Android 4.4's fonts lack it. */
public final class ChevronView extends View {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ChevronView(Context context, int color) {
        super(context);
        ink.setColor(color);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(Ui.dp(context, 2));
        ink.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int size = Ui.dp(getContext(), 18);
        setMeasuredDimension(size, size);
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        canvas.drawLine(w * 0.25f, h * 0.62f, w * 0.5f, h * 0.38f, ink);
        canvas.drawLine(w * 0.5f, h * 0.38f, w * 0.75f, h * 0.62f, ink);
    }
}
