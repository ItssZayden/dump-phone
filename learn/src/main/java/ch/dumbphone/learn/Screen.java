package ch.dumbphone.learn;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/** The layout of a lesson or a game: a caption on top, the content in the middle, one action at the bottom. */
final class Screen {
    private Screen() {}

    /** A page with room around it, set as the activity's content. */
    static LinearLayout page(Activity activity) {
        LinearLayout page = Ui.column(activity);
        int side = Ui.dp(activity, 24);
        page.setPadding(side, Ui.dp(activity, 16), side, Ui.dp(activity, 20));
        activity.setContentView(page);
        return page;
    }

    /**
     * Fills {@code page}: the content scrolls when long. Views keep their own size: an empty view given "as high
     * as its content" would take all the room there is.
     */
    static void fill(Activity activity, LinearLayout page, String caption, View content, View action) {
        page.removeAllViews();
        page.addView(Ui.text(activity, caption, 13, Font.MEDIUM, Palette.SECONDARY));
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(content);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(action);
    }

    /** Views one under the other, in the middle of the height. */
    static LinearLayout column(Activity activity, View... views) {
        LinearLayout column = Ui.column(activity);
        column.setGravity(Gravity.CENTER_VERTICAL);
        for (View view : views) column.addView(view);
        return column;
    }

    /** A card with a name and a line under it. */
    static LinearLayout card(Activity activity, String name, String note) {
        LinearLayout card = Ui.column(activity);
        card.setBackground(Ui.card(activity));
        int pad = Ui.dp(activity, 18);
        card.setPadding(pad, pad, pad, pad);
        card.addView(Ui.text(activity, name, 20, Font.BOLD, Palette.LABEL));
        card.addView(Ui.gap(activity, 6));
        card.addView(Ui.text(activity, note, 13, Font.MEDIUM, Palette.SECONDARY));
        return card;
    }

    static TextView big(Activity activity, String text, int color) {
        return SessionEnd.centred(activity, text, 24, Font.LIGHT, color);
    }
}
