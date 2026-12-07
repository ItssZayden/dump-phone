package ch.dumbphone.sumiflow;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/**
 * A dialog in SumiFlow's colours and fonts, not the phone's: a card of the theme with a title in the book's serif,
 * a body that scrolls when long, and text buttons in the accent colour along the bottom.
 */
final class SumiDialog {
    private static Typeface serif;
    private static Typeface serifBold;

    private final Context context;
    private final Dialog dialog;
    private final LinearLayout body;
    private final LinearLayout buttons;
    private Runnable onCancel = () -> { };

    SumiDialog(Context context, String title) {
        this.context = context;
        dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout card = Ui.column(context);
        card.setBackground(Ui.rounded(Palette.CARD, Ui.dp(context, 18)));
        int pad = Ui.dp(context, 20);
        card.setPadding(pad, pad, pad, pad / 2);
        TextView heading = Ui.text(context, title, 22, Font.BOLD, Palette.LABEL);
        heading.setTypeface(serif(context, true));
        card.addView(heading, Ui.matchWidth());
        body = Ui.column(context);
        ScrollView scroll = new ScrollView(context);
        scroll.addView(body);
        // a long body shrinks to the room the title and the buttons leave
        card.addView(scroll, new LinearLayout.LayoutParams(-1, -2, 1f));
        buttons = new LinearLayout(context);
        buttons.setGravity(Gravity.END);
        card.addView(buttons, Ui.matchWidth());
        // a margin above and below, so a long dialog does not touch the screen's edges
        FrameLayout margin = new FrameLayout(context);
        margin.setPadding(0, pad, 0, pad);
        margin.addView(card);
        dialog.setContentView(margin);
        dialog.setOnCancelListener(d -> onCancel.run());
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(0));
    }

    /** The book's serif, the bundled Noto Serif, loaded once. */
    static synchronized Typeface serif(Context context, boolean bold) {
        if (serif == null) {
            serif = Typeface.createFromAsset(context.getAssets(), "sumiflow/fonts/NotoSerif-Regular.ttf");
            serifBold = Typeface.createFromAsset(context.getAssets(), "sumiflow/fonts/NotoSerif-Bold.ttf");
        }
        return bold ? serifBold : serif;
    }

    /** Text to read, in the book's serif. */
    TextView text(CharSequence text) {
        TextView view = Ui.text(context, "", 17, Font.REGULAR, Palette.LABEL);
        view.setTypeface(serif(context, false));
        view.setText(text);
        view.setLineSpacing(0, 1.2f);
        view.setPadding(0, Ui.dp(context, 12), 0, 0);
        body.addView(view, Ui.matchWidth());
        return view;
    }

    void add(View view) {
        body.addView(view, Ui.matchWidth());
    }

    /** A button that closes the dialog, then runs its action. */
    SumiDialog button(String label, Runnable action) {
        return stay(label, () -> {
            dialog.dismiss();
            action.run();
        });
    }

    /** A button that runs its action and leaves the dialog open. */
    SumiDialog stay(String label, Runnable action) {
        TextView button = Ui.text(context, label, 15, Font.MEDIUM, Palette.ACCENT);
        int pad = Ui.dp(context, 12);
        button.setPadding(pad, pad, pad, pad);
        button.setBackground(Ui.pressable(context));
        button.setOnClickListener(v -> action.run());
        buttons.addView(button);
        return this;
    }

    /** Run when the dialog is left with the back key or a tap outside it. */
    SumiDialog onCancel(Runnable action) {
        onCancel = action;
        return this;
    }

    /** Nearly as wide as the screen, as KOReader's dictionary window; set once shown, or the system's width wins. */
    void show() {
        dialog.show();
        dialog.getWindow().setLayout(context.getResources().getDisplayMetrics().widthPixels - Ui.dp(context, 24), -2);
    }
}
