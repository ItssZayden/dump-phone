package ch.dumbphone.sumiflow;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import ch.dumbphone.core.reader.Frontlight;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/**
 * KOReader's « Éclairage »: the light of SumiFlow's window, never the phone's. A slider from 1 to 100 %, « − » and
 * « + » one step, « Min » and « Max », and « Système » to give the light back to the phone. Each change shows at once.
 */
final class FrontlightDialog {
    interface Chosen {
        void light(Frontlight light);
    }

    private static final int HALF = 50;

    private final Chosen chosen;
    private final TextView level;
    private final SeekBar slider;
    private Frontlight now;

    private FrontlightDialog(Context context, Frontlight start, Chosen chosen) {
        this.chosen = chosen;
        SumiDialog dialog = new SumiDialog(context, "Éclairage");
        level = Ui.text(context, "", 34, Font.LIGHT, Palette.LABEL);
        level.setGravity(Gravity.CENTER);
        level.setPadding(0, Ui.dp(context, 14), 0, Ui.dp(context, 10));
        dialog.add(level);
        slider = slider(context);
        dialog.add(slider);
        dialog.add(steps(context));
        dialog.stay("Système", () -> choose(Frontlight.SYSTEM)).button("Fermer", () -> { }).show();
        show(start);
    }

    static void show(Context context, Frontlight start, Chosen chosen) {
        new FrontlightDialog(context, start, chosen);
    }

    /** 0 to 99 on the bar is 1 to 100 %. */
    private SeekBar slider(Context context) {
        return ThemedSlider.make(context, Frontlight.MAX.percent - 1, false, (value, done) -> choose(Frontlight.of(value + 1)));
    }

    private LinearLayout steps(Context context) {
        LinearLayout row = new LinearLayout(context);
        row.addView(step(context, "Min", () -> choose(Frontlight.MIN)), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(step(context, "−", () -> choose(now.minus())), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(step(context, "+", () -> choose(now.plus())), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(step(context, "Max", () -> choose(Frontlight.MAX)), new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private static TextView step(Context context, String label, Runnable action) {
        TextView button = Ui.text(context, label, 18, Font.MEDIUM, Palette.LABEL);
        button.setGravity(Gravity.CENTER);
        int pad = Ui.dp(context, 12);
        button.setPadding(0, pad, 0, pad);
        button.setBackground(Ui.pressable(context));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private void choose(Frontlight light) {
        show(light);
        chosen.light(light);
    }

    /** The system's light shows the bar half-way, where « − » and « + » start from. */
    private void show(Frontlight light) {
        now = light;
        level.setText(light.label());
        slider.setProgress((light.isSystem() ? HALF : light.percent) - 1);
    }
}
