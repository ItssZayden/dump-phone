package ch.dumbphone.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A row of chips with one chosen: the screen's views or sorts. It remembers the choice. */
public final class Tabs extends LinearLayout {
    private final TextView[] items;
    private final Runnable onChange;
    private int selected;

    private Tabs(Context context, Runnable onChange, String... labels) {
        super(context);
        this.onChange = onChange;
        items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) addItem(context, labels[i], i);
        select(0);
    }

    /** {@code onChange} runs after the user picks another tab; read it with {@link #selected()}. */
    public static Tabs of(Context context, Runnable onChange, String... labels) {
        return new Tabs(context, onChange, labels);
    }

    private void addItem(Context context, String label, final int index) {
        TextView item = Ui.chip(context, label, false);
        item.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                select(index);
                onChange.run();
            }
        });
        items[index] = item;
        LayoutParams place = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        place.rightMargin = Ui.dp(context, 8);
        addView(item, place);
    }

    /** Changes the words of a tab, e.g. to show a count. */
    public void label(int index, String label) {
        items[index].setText(label);
    }

    public int selected() {
        return selected;
    }

    /** Highlights a tab without calling back, e.g. to show a saved choice. */
    public void select(int index) {
        selected = index;
        for (int i = 0; i < items.length; i++) Ui.choose(getContext(), items[i], i == index);
    }
}
