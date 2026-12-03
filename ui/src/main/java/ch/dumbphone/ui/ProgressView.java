package ch.dumbphone.ui;

import android.content.Context;
import android.view.View;

/** A view that draws how far something got, from 0 to 1. */
public abstract class ProgressView extends View {
    protected float progress;

    protected ProgressView(Context context) {
        super(context);
    }

    /** From 0 to 1; values outside are clamped. */
    public void setProgress(double value) {
        progress = (float) Math.max(0, Math.min(1, value));
        invalidate();
    }
}
