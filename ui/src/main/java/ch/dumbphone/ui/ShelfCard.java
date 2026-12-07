package ch.dumbphone.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/** The large card of a book, a series or an episode: who made it, its title, how far it is, and two notes below. */
public final class ShelfCard {
    private ShelfCard() {}

    public static View make(Context context, String caption, String title, double progress, String footerLeft,
            String footerRight, View.OnClickListener open) {
        LinearLayout card = Ui.column(context);
        card.setBackground(Ui.card(context));
        int pad = Ui.dp(context, 14);
        card.setPadding(Ui.dp(context, 16), pad, Ui.dp(context, 16), pad);
        card.addView(Ui.text(context, caption, 12, Font.MEDIUM, Palette.SECONDARY));
        card.addView(Ui.gap(context, 4));
        card.addView(Ui.text(context, title, 16, Font.BOLD, Palette.LABEL));
        card.addView(Ui.gap(context, 12));
        ProgressLine line = new ProgressLine(context);
        line.setCut(Palette.CARD);
        line.setProgress(progress);
        card.addView(line, Ui.matchWidth());
        card.addView(Ui.gap(context, 8));
        card.addView(footer(context, footerLeft, footerRight), Ui.matchWidth());
        card.setOnClickListener(open);
        return card;
    }

    private static View footer(Context context, String left, String right) {
        LinearLayout footer = new LinearLayout(context);
        footer.addView(Ui.text(context, left, 12, Font.REGULAR, Palette.SECONDARY), new LinearLayout.LayoutParams(0, -2, 1f));
        footer.addView(Ui.text(context, right, 12, Font.REGULAR, Palette.SECONDARY));
        return footer;
    }
}
