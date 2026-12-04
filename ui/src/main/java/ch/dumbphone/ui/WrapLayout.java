package ch.dumbphone.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Lays its children out like words on a page: left to right, going to a new line when one is full. */
public final class WrapLayout extends ViewGroup {
    private final int gap;

    /** {@code gapDp}: the space between two children, and between two lines. */
    public WrapLayout(Context context, float gapDp) {
        super(context);
        gap = Ui.dp(context, gapDp);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        measureChildren(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED);
        setMeasuredDimension(width, place(width, false));
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        place(right - left, true);
    }

    /** Walks the children line by line; lays them out when asked, and answers the height they take. */
    private int place(int width, boolean layout) {
        Lines lines = new Lines(width);
        for (int i = 0; i < getChildCount(); i++) lines.take(getChildAt(i), layout);
        return lines.y + lines.height;
    }

    /** Where the next child goes: along the line, or at the start of a new one when the line is full. */
    private final class Lines {
        private final int width;
        private int x;
        int y;
        /** Of the line being filled. */
        int height;

        Lines(int width) {
            this.width = width;
        }

        void take(View child, boolean layout) {
            if (isFull(child)) newLine();
            if (layout) child.layout(x, y, x + child.getMeasuredWidth(), y + child.getMeasuredHeight());
            x += child.getMeasuredWidth() + gap;
            height = Math.max(height, child.getMeasuredHeight());
        }

        /** A line always takes its first child, however wide. */
        private boolean isFull(View child) {
            return x > 0 && x + child.getMeasuredWidth() > width;
        }

        private void newLine() {
            x = 0;
            y += height + gap;
            height = 0;
        }
    }
}
