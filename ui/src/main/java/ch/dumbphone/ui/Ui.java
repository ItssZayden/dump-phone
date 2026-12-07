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
import ch.dumbphone.core.theme.Tint;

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
        TextView title = text(context, value, 26, Font.BOLD, Palette.LABEL);
        title.setPadding(0, dp(context, 20), 0, dp(context, 14));
        return title;
    }

    /** Small grey caption above a group. */
    public static TextView caption(Context context, String value) {
        return text(context, value, 12, Font.MEDIUM, Palette.SECONDARY);
    }

    /** What a search field says after each change. */
    public interface Typed {
        void typed(String text);
    }

    /** A rounded search field on the card colour, starting with {@code text}; {@code typed} runs after each change. */
    public static android.widget.EditText searchField(Context context, String hint, String text, final Typed typed) {
        android.widget.EditText field = new android.widget.EditText(context);
        field.setHint(hint);
        field.setText(text);
        field.setSingleLine(true);
        field.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        field.setTypeface(Font.REGULAR.typeface(context));
        field.setTextColor(Palette.LABEL);
        field.setHintTextColor(Palette.SECONDARY);
        field.setBackground(rounded(Palette.CARD, dp(context, 12)));
        field.setPadding(dp(context, 14), dp(context, 11), dp(context, 14), dp(context, 11));
        field.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {}

            @Override public void afterTextChanged(android.text.Editable changed) {
                typed.typed(changed.toString());
            }
        });
        return field;
    }

    /** The main action of a screen: a tall pill in the accent colour, its label in white. */
    public static TextView primaryButton(Context context, String label, View.OnClickListener action) {
        TextView button = text(context, label, 15, Font.MEDIUM, Palette.ON_ACCENT);
        button.setGravity(android.view.Gravity.CENTER);
        button.setMinHeight(dp(context, 48));
        button.setPadding(dp(context, 20), 0, dp(context, 20), 0);
        button.setBackground(pill(context, Palette.ACCENT, Tint.mix(Palette.ACCENT, Palette.LABEL, 0.2)));
        button.setOnClickListener(action);
        return button;
    }

    /** A small rounded choice; a chosen one sits on the soft accent. */
    public static TextView chip(Context context, String label, boolean chosen) {
        TextView chip = text(context, label, 13, Font.MEDIUM, Palette.LABEL);
        chip.setGravity(android.view.Gravity.CENTER);
        chip.setMinHeight(dp(context, 32));
        chip.setPadding(dp(context, 14), 0, dp(context, 14), 0);
        choose(context, chip, chosen);
        return chip;
    }

    /** Shows a chip as chosen or not. */
    public static void choose(Context context, TextView chip, boolean chosen) {
        chip.setTextColor(chosen ? Palette.DEEP_ACCENT : Palette.LABEL);
        chip.setBackground(chosen ? pill(context, Palette.SOFT_ACCENT, Palette.SOFT_ACCENT)
                : pill(context, Palette.CARD, Palette.CARD_PRESSED));
    }

    /** A short count on the soft accent, such as "3" cards due or "pause 10 s". */
    public static TextView badge(Context context, String value) {
        TextView badge = text(context, value, 11, Font.MEDIUM, Palette.DEEP_ACCENT);
        badge.setPadding(dp(context, 8), dp(context, 3), dp(context, 8), dp(context, 3));
        badge.setBackground(rounded(Palette.SOFT_ACCENT, dp(context, 10)));
        return badge;
    }

    /** A figure over its name, on a card: "12" over "jours". */
    public static LinearLayout tile(Context context, String value, String label) {
        LinearLayout tile = column(context);
        int pad = dp(context, 12);
        tile.setPadding(pad, pad, pad, pad);
        tile.setBackground(rounded(Palette.CARD, dp(context, 14)));
        tile.addView(text(context, value, 20, Font.BOLD, Palette.LABEL));
        tile.addView(gap(context, 4));
        tile.addView(text(context, label, 12, Font.REGULAR, Palette.SECONDARY));
        return tile;
    }

    /** The first letter of a name in a rounded square: the icon of an app or a deck. */
    public static TextView letterTile(Context context, String name, boolean highlighted) {
        TextView tile = text(context, firstLetter(name), 16, Font.BOLD, highlighted ? Palette.DEEP_ACCENT : Palette.LABEL);
        tile.setGravity(android.view.Gravity.CENTER);
        tile.setBackground(rounded(highlighted ? Palette.SOFT_ACCENT : Palette.CARD, dp(context, 14)));
        tile.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 44), dp(context, 44)));
        return tile;
    }

    private static String firstLetter(String name) {
        return name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.FRENCH);
    }

    /** Draws {@code text} with its middle at ({@code x}, {@code y}). */
    public static void drawCentred(android.graphics.Canvas canvas, String text, float x, float y, android.graphics.Paint ink) {
        canvas.drawText(text, x, y - (ink.descent() + ink.ascent()) / 2, ink);
    }

    /** A dark card on a light page (and the reverse on the dark theme): background {@link Palette#LABEL}. */
    public static Drawable inverseCard(Context context) {
        return rounded(Palette.LABEL, dp(context, 18));
    }

    /** A fully rounded background that darkens a little while pressed. */
    private static Drawable pill(Context context, int color, int pressed) {
        float radius = dp(context, 24);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, rounded(pressed, radius));
        states.addState(new int[] {}, rounded(color, radius));
        return states;
    }

    /** Lays views side by side with equal widths and a gap between them. */
    public static LinearLayout row(Context context, View... views) {
        LinearLayout row = new LinearLayout(context);
        for (int i = 0; i < views.length; i++) {
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, -2, 1f);
            place.leftMargin = i == 0 ? 0 : dp(context, 8);
            row.addView(views[i], place);
        }
        return row;
    }

    public static Drawable rounded(int color, float radiusPx) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radiusPx);
        return shape;
    }

    /** Card background that lights up a little while pressed. */
    public static Drawable card(Context context) {
        float radius = dp(context, 18);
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
