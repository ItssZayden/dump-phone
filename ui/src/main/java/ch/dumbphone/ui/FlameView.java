package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** The flame of a streak: in the accent colour once today counts, grey while the day is still to do. */
public final class FlameView extends View {
    private final Paint outer = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path flame = new Path();
    private final Path heart = new Path();

    public FlameView(Context context) {
        super(context);
        inner.setColor(Palette.BACKGROUND);
        setLit(false);
    }

    public void setLit(boolean lit) {
        outer.setColor(lit ? Palette.ACCENT : Palette.TERTIARY);
        invalidate();
    }

    /** Both shapes are drawn on a square of side 1, then stretched to the view. */
    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        flame.rewind();
        flame.moveTo(0.50f * w, 0.00f * h);
        flame.cubicTo(0.55f * w, 0.25f * h, 0.95f * w, 0.40f * h, 0.90f * w, 0.68f * h);
        flame.cubicTo(0.87f * w, 0.88f * h, 0.70f * w, 1.00f * h, 0.50f * w, 1.00f * h);
        flame.cubicTo(0.30f * w, 1.00f * h, 0.13f * w, 0.88f * h, 0.10f * w, 0.68f * h);
        flame.cubicTo(0.07f * w, 0.50f * h, 0.20f * w, 0.38f * h, 0.30f * w, 0.28f * h);
        flame.cubicTo(0.33f * w, 0.40f * h, 0.38f * w, 0.45f * h, 0.42f * w, 0.45f * h);
        flame.cubicTo(0.40f * w, 0.30f * h, 0.42f * w, 0.12f * h, 0.50f * w, 0.00f * h);
        flame.close();
        heart.rewind();
        heart.moveTo(0.50f * w, 0.58f * h);
        heart.cubicTo(0.60f * w, 0.70f * h, 0.66f * w, 0.78f * h, 0.64f * w, 0.85f * h);
        heart.cubicTo(0.62f * w, 0.93f * h, 0.56f * w, 0.96f * h, 0.50f * w, 0.96f * h);
        heart.cubicTo(0.44f * w, 0.96f * h, 0.38f * w, 0.93f * h, 0.36f * w, 0.85f * h);
        heart.cubicTo(0.34f * w, 0.78f * h, 0.40f * w, 0.70f * h, 0.50f * w, 0.58f * h);
        heart.close();
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.drawPath(flame, outer);
        canvas.drawPath(heart, inner);
    }
}
