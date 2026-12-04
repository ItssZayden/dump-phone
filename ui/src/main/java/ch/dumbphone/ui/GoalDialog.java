package ch.dumbphone.ui;

import android.app.AlertDialog;
import android.content.Context;

/** The dialog that asks for a daily goal among a few amounts, such as "20 minutes par jour". */
public final class GoalDialog {
    /** Told the amount picked. */
    public interface Picked {
        void amount(int amount);
    }

    private GoalDialog() {}

    /** {@code unit} follows each amount, as in "20" + " minutes par jour". */
    public static void show(Context context, String title, final int[] amounts, String unit, final Picked picked) {
        String[] labels = new String[amounts.length];
        for (int i = 0; i < labels.length; i++) labels[i] = amounts[i] + unit;
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setTitle(title)
                .setItems(labels, (d, which) -> picked.amount(amounts[which]))
                .show();
    }
}
