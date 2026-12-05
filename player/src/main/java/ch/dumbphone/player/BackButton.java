package ch.dumbphone.player;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/** "‹  Onde" at the top of a screen opened from Onde: it closes the screen. */
final class BackButton {
    private BackButton() {}

    static View make(Activity screen, int topDp, int bottomDp) {
        TextView back = Ui.text(screen, "‹  Onde", 17, Font.REGULAR, Palette.ACCENT);
        back.setPadding(0, Ui.dp(screen, topDp), Ui.dp(screen, 16), Ui.dp(screen, bottomDp));
        back.setOnClickListener(v -> screen.finish());
        return back;
    }
}
