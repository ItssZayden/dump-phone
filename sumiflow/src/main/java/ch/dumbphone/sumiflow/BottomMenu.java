package ch.dumbphone.sumiflow;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.menu.ConfigMenu;
import ch.dumbphone.ui.Ui;

/**
 * KOReader's bottom menu, drawn: one row per option of the tab shown, its name on the left (a long press tells its
 * values), then a row of buttons, the chosen one filled, or a bar of steps filled up to the chosen one, between
 * « − » and « + »; under them, the tab icons with the line above, open over the tab shown. A change shows at once
 * and the menu stays open; a swipe down closes it.
 */
final class BottomMenu extends LinearLayout {
    interface Listener {
        /** The menu asks to close: a swipe down. */
        void closed();

        TopMenu.Colours colours();
    }

    /** The height of one option's row. */
    static final int ROW_DP = 50;
    /** The most this menu takes: three rows (the margins) and the tabs. */
    static final int MOST_DP = 3 * ROW_DP + 56;

    private final ConfigMenu menu;
    private final Listener listener;
    private TopMenu.Colours colours;

    BottomMenu(Context context, ConfigMenu menu, Listener listener) {
        super(context);
        this.menu = menu;
        this.listener = listener;
        setOrientation(VERTICAL);
        setClickable(true);
        render();
    }

    /** A swipe down closes the menu. */
    boolean swiped(Swipe swipe) {
        if (swipe != Swipe.DOWN) return false;
        close();
        return true;
    }

    void close() {
        listener.closed();
    }

    int tab() {
        return menu.tab();
    }

    void render() {
        colours = listener.colours();
        setBackgroundColor(colours.background);
        removeAllViews();
        View border = new View(getContext());
        border.setBackgroundColor(colours.text);
        addView(border, new LayoutParams(-1, Ui.dp(getContext(), 1.5f)));
        for (ConfigMenu.Option option : menu.options()) addView(row(option), new LayoutParams(-1, dp(ROW_DP)));
        addView(tabs(), Ui.matchWidth());
    }

    private int dp(float value) {
        return Ui.dp(getContext(), value);
    }

    private View row(ConfigMenu.Option option) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), 0, dp(10), 0);
        TextView name = TopMenu.label(getContext(), option.name(), 15, colours.text);
        name.setOnLongClickListener(v -> {
            TopMenu.info(getContext(), option.values());
            return true;
        });
        row.addView(name, new LayoutParams(0, -1, 2f));
        name.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(option.isProgress() ? progress(option) : toggle(option), new LayoutParams(0, dp(34), 5f));
        return row;
    }

    /** KOReader's "ToggleSwitch": a framed row of buttons, the chosen one filled. */
    private View toggle(ConfigMenu.Option option) {
        LinearLayout buttons = new LinearLayout(getContext());
        buttons.setBackground(frame(colours.background));
        String[] labels = option.labels();
        for (int i = 0; i < labels.length; i++) buttons.addView(button(option, labels[i], i), new LayoutParams(0, -1, 1f));
        return buttons;
    }

    /** One button of a toggle; the chosen one is filled. */
    private TextView button(ConfigMenu.Option option, String label, int step) {
        boolean chosen = step == option.at();
        TextView button = TopMenu.label(getContext(), label, 14, chosen ? colours.background : colours.text);
        button.setGravity(Gravity.CENTER);
        button.setSingleLine(true);
        if (chosen) button.setBackground(frame(colours.text));
        button.setOnClickListener(v -> chosen(option, step));
        return button;
    }

    /** KOReader's "ButtonProgressWidget": one framed block per step, filled up to the chosen one. */
    private View progress(ConfigMenu.Option option) {
        LinearLayout bar = new LinearLayout(getContext());
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(sign("−", v -> {
            option.less();
            render();
        }), new LayoutParams(dp(30), -1));
        for (int i = 0; i < option.count(); i++) {
            View block = new View(getContext());
            block.setBackground(frame(i <= option.at() ? colours.text : colours.background));
            int step = i;
            block.setOnClickListener(v -> chosen(option, step));
            LayoutParams size = new LayoutParams(0, dp(20), 1f);
            size.setMargins(dp(1), 0, dp(1), 0);
            bar.addView(block, size);
        }
        bar.addView(sign("+", v -> {
            option.more();
            render();
        }), new LayoutParams(dp(30), -1));
        return bar;
    }

    private void chosen(ConfigMenu.Option option, int step) {
        option.choose(step);
        render();
    }

    private TextView sign(String text, View.OnClickListener action) {
        TextView sign = TopMenu.label(getContext(), text, 20, colours.text);
        sign.setGravity(Gravity.CENTER);
        sign.setOnClickListener(action);
        return sign;
    }

    /** A box filled with {@code fill}, framed with the text's colour. */
    private GradientDrawable frame(int fill) {
        GradientDrawable box = new GradientDrawable();
        box.setColor(fill);
        box.setStroke(dp(1), colours.text);
        box.setCornerRadius(dp(3));
        return box;
    }

    private View tabs() {
        TabBar bar = new TabBar(getContext(), menu.tab(), colours.text, true);
        int pad = dp(5);
        bar.setPadding(0, pad, 0, pad);
        for (int i = 0; i < menu.tabCount(); i++) {
            KoIcons.IconView icon = new KoIcons.IconView(getContext(), menu.icon(i), colours.text);
            int index = i;
            icon.setOnClickListener(v -> {
                menu.show(index);
                render();
            });
            bar.addView(icon, new LayoutParams(0, dp(34), 1f));
        }
        return bar;
    }
}
