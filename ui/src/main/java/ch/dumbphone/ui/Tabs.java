package ch.dumbphone.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** iOS-style segmented control: a rounded strip with one highlighted choice. It remembers the choice. */
public final class Tabs extends LinearLayout {
    private final TextView[] items;
    private final Runnable onChange;
    private int selected;

    private Tabs(Context context, Runnable onChange, String... labels) {
        super(context);
        this.onChange = onChange;
        int pad = Ui.dp(context, 3);
        setPadding(pad, pad, pad, pad);
        setBackground(Ui.rounded(Palette.CARD, Ui.dp(context, 10)));
        items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) addItem(context, labels[i], i);
        select(0);
    }

    /** {@code onChange} runs after the user picks another tab; read it with {@link #selected()}. */
    public static Tabs of(Context context, Runnable onChange, String... labels) {
        return new Tabs(context, onChange, labels);
    }

    private void addItem(Context context, String label, final int index) {
        TextView item = Ui.text(context, label, 14, Font.MEDIUM, Palette.SECONDARY);
        item.setGravity(Gravity.CENTER);
        item.setPadding(0, Ui.dp(context, 8), 0, Ui.dp(context, 8));
        item.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                select(index);
                onChange.run();
            }
        });
        items[index] = item;
        addView(item, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
    }

    public int selected() {
        return selected;
    }

    /** Highlights a tab without calling back, e.g. to show a saved choice. */
    public void select(int index) {
        selected = index;
        for (int i = 0; i < items.length; i++) highlight(items[i], i == index);
    }

    private void highlight(TextView item, boolean on) {
        if (on) {
            item.setTextColor(Palette.LABEL);
            item.setBackground(Ui.rounded(Palette.CARD_PRESSED, Ui.dp(getContext(), 8)));
        } else {
            item.setTextColor(Palette.SECONDARY);
            item.setBackground(null);
        }
    }
}
