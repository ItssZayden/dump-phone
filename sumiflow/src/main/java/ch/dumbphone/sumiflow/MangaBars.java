package ch.dumbphone.sumiflow;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import ch.dumbphone.core.reader.PageSlider;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/**
 * As Google Play Books shows them over a manga page, after a tap in the middle: at the top the way back, the title
 * and the menu; at the bottom a slider over the pages, its first page on the right when read from right to left,
 * and « 12 / 63 ». Another tap in the middle hides them.
 */
final class MangaBars {
    interface Slid {
        void to(int page);
    }

    private final Context context;
    private final LinearLayout top;
    private final LinearLayout bottom;
    private final TextView title;
    private final TextView where;
    private final Slid slid;
    private SeekBar slider;
    private int count;
    private boolean rightToLeft;

    MangaBars(Context context, Runnable close, Runnable more, Slid slid) {
        this.context = context;
        this.slid = slid;
        top = bar(context);
        top.addView(button("‹", close));
        title = Ui.text(context, "", 16, Font.MEDIUM, Palette.LABEL);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        top.addView(button("•••", more)); // "⋯" is in none of the phone's fonts
        bottom = bar(context);
        where = Ui.text(context, "", 14, Font.MEDIUM, Palette.SECONDARY);
        bottom.addView(where);
        hide();
    }

    private static LinearLayout bar(Context context) {
        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Palette.CARD);
        int pad = Ui.dp(context, 8);
        bar.setPadding(pad, pad, 2 * pad, pad);
        return bar;
    }

    private TextView button(String label, Runnable action) {
        TextView button = Ui.text(context, label, 24, Font.MEDIUM, Palette.ACCENT);
        int pad = Ui.dp(context, 12);
        button.setPadding(pad, 0, pad, 0);
        button.setBackground(Ui.pressable(context));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    /**
     * On top of whatever the holder shows now: the page, or the strip once it is measured. Called again, the bars
     * move back on top instead of being added twice.
     */
    void attach(FrameLayout holder) {
        holder.removeView(top);
        holder.removeView(bottom);
        holder.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        holder.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
    }

    /** A chapter of {@code pages} pages, read one way or the other: a new slider for it. */
    void chapter(String name, int pages, boolean turnedAround) {
        count = pages;
        rightToLeft = turnedAround;
        title.setText(name);
        bottom.removeView(slider);
        slider = ThemedSlider.make(context, Math.max(0, pages - 1), turnedAround, this::moved);
        bottom.addView(slider, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    /** While sliding, the label follows the finger; the page changes when it lets go. */
    private void moved(int value, boolean done) {
        int page = PageSlider.mirror(value, count, rightToLeft);
        where.setText(PageSlider.label(page, count));
        if (done) slid.to(page);
    }

    void at(int page) {
        where.setText(PageSlider.label(page, count));
        slider.setProgress(PageSlider.mirror(page, count, rightToLeft));
    }

    void toggle() {
        show(top.getVisibility() != View.VISIBLE);
    }

    void hide() {
        show(false);
    }

    private void show(boolean shown) {
        int visibility = shown ? View.VISIBLE : View.GONE;
        top.setVisibility(visibility);
        bottom.setVisibility(visibility);
    }
}
