package ch.dumbphone.sumiflow;

import android.content.Context;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.widget.SeekBar;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/** A slider in the theme's colours, not Android's blue: a grey track, the accent for the part done, an accent dot. */
final class ThemedSlider {
    /** Told each move; {@code done} once the finger leaves the slider. */
    interface Moved {
        void to(int value, boolean done);
    }

    private ThemedSlider() {}

    /** From 0 to {@code max}. Turned around (right to left), the accent is on the right of the dot. */
    static SeekBar make(Context context, int max, boolean turnedAround, Moved moved) {
        SeekBar bar = new SeekBar(context);
        bar.setMax(max);
        bar.setProgressDrawable(turnedAround ? track(context, Palette.ACCENT, Palette.TERTIARY)
                : track(context, Palette.TERTIARY, Palette.ACCENT));
        bar.setThumb(dot(context));
        int pad = Ui.dp(context, 14);
        bar.setPadding(pad, pad, pad, pad);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int value, boolean byUser) {
                if (byUser) moved.to(value, false);
            }

            @Override public void onStartTrackingTouch(SeekBar b) {}

            @Override public void onStopTrackingTouch(SeekBar b) {
                moved.to(b.getProgress(), true);
            }
        });
        return bar;
    }

    private static Drawable track(Context context, int rest, int done) {
        float radius = Ui.dp(context, 3);
        Drawable part = new ClipDrawable(Ui.rounded(done, radius), Gravity.LEFT, ClipDrawable.HORIZONTAL);
        LayerDrawable track = new LayerDrawable(new Drawable[] {Ui.rounded(rest, radius), part});
        track.setId(0, android.R.id.background);
        track.setId(1, android.R.id.progress);
        return track;
    }

    private static Drawable dot(Context context) {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Palette.ACCENT);
        int size = Ui.dp(context, 22);
        dot.setSize(size, size);
        return dot;
    }
}
