package ch.dumbphone.ui;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The bar at the bottom of a screen: one equal place per part, the chosen one on the soft accent. */
public final class BottomNav extends LinearLayout {
    private final TextView[] items;
    private final Runnable onChange;
    private int selected;

    private BottomNav(Context context, Runnable onChange, String... labels) {
        super(context);
        this.onChange = onChange;
        setBackgroundColor(Palette.BACKGROUND);
        setPadding(Ui.dp(context, 4), Ui.dp(context, 8), Ui.dp(context, 4), Ui.dp(context, 10));
        items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) addItem(context, labels[i], i);
        select(0);
    }

    /** {@code onChange} runs after the user picks another part; read it with {@link #selected()}. */
    public static BottomNav of(Context context, Runnable onChange, String... labels) {
        return new BottomNav(context, onChange, labels);
    }

    private void addItem(Context context, String label, final int index) {
        TextView item = Ui.text(context, label, 12, Font.MEDIUM, Palette.SECONDARY);
        item.setGravity(Gravity.CENTER);
        item.setSingleLine(true);
        item.setMinHeight(Ui.dp(context, 36));
        item.setOnClickListener(v -> pick(index));
        items[index] = item;
        LayoutParams place = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        place.leftMargin = Ui.dp(context, 2);
        place.rightMargin = Ui.dp(context, 2);
        addView(item, place);
    }

    private void pick(int index) {
        select(index);
        onChange.run();
    }

    public int selected() {
        return selected;
    }

    /** Shows a part as chosen without calling back. */
    public void select(int index) {
        selected = index;
        for (int i = 0; i < items.length; i++) highlight(items[i], i == index);
    }

    private void highlight(TextView item, boolean on) {
        item.setTextColor(on ? Palette.DEEP_ACCENT : Palette.SECONDARY);
        item.setBackground(on ? Ui.rounded(Palette.SOFT_ACCENT, Ui.dp(getContext(), 18)) : null);
    }
}
