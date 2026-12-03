package ch.dumbphone.journal;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import ch.dumbphone.core.journal.WeekBars;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/** Seven rounded bars, oldest day first; today is drawn in the accent colour. */
final class WeekChart extends View {
    /**
     * Indexed by {@link WeekBars.Style}: empty, read, today. Read from the palette per chart, never
     * kept in a static: a static would freeze the theme of the first screen that loaded the class.
     */
    private final int[] colors = {Palette.TERTIARY, Palette.LABEL, Palette.ACCENT};
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private long[] seconds = new long[7];
    private String[] days = new String[7];

    WeekChart(Context context) {
        super(context);
        label.setTypeface(Font.MEDIUM.typeface(context));
        label.setTextSize(Ui.dp(context, 12));
        label.setTextAlign(Paint.Align.CENTER);
        label.setColor(Palette.SECONDARY);
    }

    void show(long[] seconds, String[] days) {
        this.seconds = seconds;
        this.days = days;
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Ui.dp(getContext(), 150));
    }

    @Override protected void onDraw(Canvas canvas) {
        double[] heights = WeekBars.heights(seconds);
        for (int i = 0; i < 7; i++) drawDay(canvas, i, heights[i]);
    }

    private void drawDay(Canvas canvas, int i, double share) {
        float slot = getWidth() / 7f, width = slot * 0.42f, radius = width / 2;
        float chartHeight = getHeight() - Ui.dp(getContext(), 22);
        float centre = slot * i + slot / 2;
        float height = Math.max(width, (float) (chartHeight * share));
        bar.setColor(colors[WeekBars.style(i, seconds[i]).ordinal()]);
        rect.set(centre - width / 2, chartHeight - height, centre + width / 2, chartHeight);
        canvas.drawRoundRect(rect, radius, radius, bar);
        canvas.drawText(days[i], centre, getHeight() - Ui.dp(getContext(), 4), label);
    }
}
