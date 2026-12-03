package ch.dumbphone.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.EditText;
import ch.dumbphone.core.launcher.HomeQuote;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;

/** The dialog that changes the home screen quote, shared by the home screen and the settings. */
final class QuoteEditor {
    private QuoteEditor() {}

    static void show(final Activity activity, final Store store, final Runnable done) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(activity, Palette.dialogTheme());
        final EditText field = Ui.dialogField(dialog);
        field.setText(HomeQuote.editable(store.quote()));
        field.setMinLines(3);
        int pad = Ui.dp(activity, 20);
        field.setPadding(pad, pad, pad, pad);
        dialog.setTitle("Votre citation")
                .setMessage("**gras**   _italique_   *couleur*\n***gras et couleur***   **_gras italique_**")
                .setView(field)
                .setPositiveButton("Enregistrer", (d, which) -> {
                    store.setQuote(field.getText().toString());
                    done.run();
                })
                .setNeutralButton("Citation du jour", (d, which) -> {
                    store.setQuote("");
                    done.run();
                })
                .setNegativeButton("Annuler", null)
                .show();
    }
}
