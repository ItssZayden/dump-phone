package ch.dumbphone.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Small builders so every screen is assembled from the same few pieces. */
public final class Ui {
    private Ui() {}

    public static int dp(Context context, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    public static TextView text(Context context, String value, float sizeSp, Font font, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTypeface(font.typeface(context));
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        return view;
    }

    /** iOS-style large title at the top of a screen. */
    public static TextView largeTitle(Context context, String value) {
        TextView title = text(context, value, 34, Font.BOLD, Palette.LABEL);
        title.setPadding(0, dp(context, 24), 0, dp(context, 16));
        return title;
    }

    /** Small grey caption above a group, like iOS section headers. */
    public static TextView caption(Context context, String value) {
        return text(context, value.toUpperCase(java.util.Locale.FRENCH), 13, Font.MEDIUM, Palette.SECONDARY);
    }

    public static Drawable rounded(int color, float radiusPx) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radiusPx);
        return shape;
    }

    /** Card background that lights up a little while pressed. */
    public static Drawable card(Context context) {
        float radius = dp(context, 14);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, rounded(Palette.CARD_PRESSED, radius));
        states.addState(new int[] {}, rounded(Palette.CARD, radius));
        return states;
    }

    /** A wide button on a card background, its label centred in the accent colour. */
    public static TextView actionButton(Context context, String label, View.OnClickListener action) {
        TextView button = text(context, label, 15, Font.MEDIUM, Palette.ACCENT);
        button.setGravity(android.view.Gravity.CENTER);
        int pad = dp(context, 14);
        button.setPadding(pad, pad, pad, pad);
        button.setBackground(card(context));
        button.setOnClickListener(action);
        return button;
    }

    /** Transparent row background that shows the press. */
    public static Drawable pressable(Context context) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, rounded(Palette.CARD_PRESSED, dp(context, 10)));
        states.addState(new int[] {}, rounded(0x00000000, 0));
        return states;
    }

    /** Makes the activity a scrolling page and returns the column to fill. */
    public static LinearLayout scrollingPage(Activity activity) {
        LinearLayout page = column(activity);
        int side = dp(activity, 20);
        page.setPadding(side, dp(activity, 8), side, dp(activity, 32));
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(page);
        activity.setContentView(scroll);
        return page;
    }

    /**
     * A text field for a dialog, styled by the dialog itself: built from the app's context, it would
     * take the app's text colour and turn white on white in the paper themes.
     */
    public static android.widget.EditText dialogField(android.app.AlertDialog.Builder dialog) {
        return new android.widget.EditText(dialog.getContext());
    }

    public static LinearLayout column(Context context) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    public static LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    public static View gap(Context context, float heightDp) {
        View gap = new View(context);
        gap.setLayoutParams(new LinearLayout.LayoutParams(1, dp(context, heightDp)));
        return gap;
    }
}
