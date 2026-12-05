package ch.dumbphone.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import java.util.Locale;

/** The large card of a book, a series or an episode: who made it, its title, how far it is, and two notes below. */
public final class ShelfCard {
    private ShelfCard() {}

    public static View make(Context context, String caption, String title, double progress, String footerLeft,
            String footerRight, View.OnClickListener open) {
        LinearLayout card = Ui.column(context);
        card.setBackground(Ui.card(context));
        int pad = Ui.dp(context, 18);
        card.setPadding(pad, pad, pad, pad);
        card.addView(Ui.text(context, caption.toUpperCase(Locale.FRENCH), 12, Font.MEDIUM, Palette.ACCENT));
        card.addView(Ui.gap(context, 6));
        card.addView(Ui.text(context, title, 20, Font.BOLD, Palette.LABEL));
        card.addView(Ui.gap(context, 14));
        ProgressLine line = new ProgressLine(context);
        line.setProgress(progress);
        card.addView(line, Ui.matchWidth());
        card.addView(Ui.gap(context, 8));
        card.addView(footer(context, footerLeft, footerRight), Ui.matchWidth());
        card.setOnClickListener(open);
        return card;
    }

    private static View footer(Context context, String left, String right) {
        LinearLayout footer = new LinearLayout(context);
        footer.addView(Ui.text(context, left, 13, Font.MEDIUM, Palette.SECONDARY), new LinearLayout.LayoutParams(0, -2, 1f));
        footer.addView(Ui.text(context, right, 13, Font.MEDIUM, Palette.SECONDARY));
        return footer;
    }
}
