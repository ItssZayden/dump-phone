package ch.dumbphone.sumiflow;

import android.content.Context;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/** The small label at the bottom of a page that says which page it is. */
final class PageBadge {
    private PageBadge() {}

    static TextView add(Context context, FrameLayout holder) {
        TextView badge = Ui.text(context, "", 12, Font.MEDIUM, Palette.SECONDARY);
        badge.setBackground(Ui.rounded(Palette.CARD, Ui.dp(context, 10)));
        int pad = Ui.dp(context, 6);
        badge.setPadding(2 * pad, pad, 2 * pad, pad);
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        place.bottomMargin = pad;
        holder.addView(badge, place);
        return badge;
    }
}
