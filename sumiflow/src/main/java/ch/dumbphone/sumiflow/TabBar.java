package ch.dumbphone.sumiflow;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.LinearLayout;
import ch.dumbphone.ui.Ui;

/**
 * KOReader's row of tab icons, with its thick line, open at the tab shown and with the tab's sides: under the row in
 * the top menu, above it in the bottom menu.
 */
final class TabBar extends LinearLayout {
    private final int open;
    private final boolean above;
    private final Paint line = new Paint();

    TabBar(Context context, int open, int colour, boolean above) {
        super(context);
        this.open = open;
        this.above = above;
        setWillNotDraw(false);
        line.setColor(colour);
        line.setStrokeWidth(Ui.dp(context, 2));
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        View tab = getChildAt(open);
        if (tab == null) return;
        float half = line.getStrokeWidth() / 2;
        float[] ys = above ? new float[] {half, tab.getBottom()} : new float[] {getHeight() - half, tab.getTop()};
        float edge = ys[0];
        float end = ys[1];
        float inset = tab.getWidth() * 0.1f;
        float left = tab.getLeft() + inset;
        float right = tab.getRight() - inset;
        canvas.drawLine(0, edge, left, edge, line);
        canvas.drawLine(right, edge, getWidth(), edge, line);
        canvas.drawLine(left, end, left, edge, line);
        canvas.drawLine(right, end, right, edge, line);
    }
}
