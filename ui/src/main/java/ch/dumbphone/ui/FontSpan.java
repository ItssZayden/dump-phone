package ch.dumbphone.ui;

import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;

/** Draws part of a text with one of the bundled Inter weights (real bold, not a smeared one). */
public final class FontSpan extends MetricAffectingSpan {
    private final Typeface typeface;

    public FontSpan(Typeface typeface) {
        this.typeface = typeface;
    }

    @Override public void updateDrawState(TextPaint paint) {
        paint.setTypeface(typeface);
    }

    @Override public void updateMeasureState(TextPaint paint) {
        paint.setTypeface(typeface);
    }
}
