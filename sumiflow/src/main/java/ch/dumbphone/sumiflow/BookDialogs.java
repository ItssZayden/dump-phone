package ch.dumbphone.sumiflow;

import android.app.AlertDialog;
import android.content.Context;
import android.text.Html;
import android.text.InputType;
import android.widget.EditText;
import ch.dumbphone.core.reader.TocEntry;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;
import java.util.List;

/**
 * The lists the reader's menu opens: table of contents, bookmarks, highlights and notes, search box and results;
 * the definitions of a word pressed long.
 */
final class BookDialogs {
    interface Pick {
        void at(int index);
    }

    interface Query {
        void typed(String words);
    }

    private BookDialogs() {}

    /** A list with the current item ticked; choosing an item closes it. */
    static void choose(Context context, String title, String[] items, int current, Pick pick) {
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setTitle(title)
                .setSingleChoiceItems(items, current, (d, which) -> {
                    d.dismiss();
                    pick.at(which);
                })
                .show();
    }

    /** Entries under a heading are indented. */
    static String[] contents(List<TocEntry> toc) {
        String[] lines = new String[toc.size()];
        for (int i = 0; i < lines.length; i++) lines[i] = indent(toc.get(i).depth) + toc.get(i).title;
        return lines;
    }

    private static String indent(int depth) {
        StringBuilder spaces = new StringBuilder();
        for (int i = 0; i < depth; i++) spaces.append("    ");
        return spaces.toString();
    }

    /** "Go there" or "delete" for one bookmark. */
    static void bookmark(Context context, String label, Runnable go, Runnable delete) {
        goOrDelete(context, label, go, delete).show();
    }

    /** "Go there", "note" or "delete" for one highlight. */
    static void highlight(Context context, String label, Runnable go, Runnable note, Runnable delete) {
        goOrDelete(context, label, go, delete).setNeutralButton("Note…", (d, w) -> note.run()).show();
    }

    private static AlertDialog.Builder goOrDelete(Context context, String label, Runnable go, Runnable delete) {
        return new AlertDialog.Builder(context, Palette.dialogTheme())
                .setTitle(label)
                .setPositiveButton("Y aller", (d, w) -> go.run())
                .setNegativeButton("Supprimer", (d, w) -> delete.run());
    }

    /** What to do with the words just chosen: highlight them, with or without a note. */
    static void chosenWords(Context context, String words, Runnable mark, Runnable note) {
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setMessage("« " + words + " »")
                .setPositiveButton("Surligner", (d, w) -> mark.run())
                .setNeutralButton("Noter…", (d, w) -> note.run())
                .setNegativeButton("Annuler", null)
                .show();
    }

    /** A word's definitions; "Surligner…" keeps the word as the start of a highlight, anything else lets it go. */
    static void definition(Context context, String word, String html, Runnable highlight, Runnable cancel) {
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setTitle(word)
                .setMessage(Html.fromHtml(html))
                .setPositiveButton("Surligner…", (d, w) -> highlight.run())
                .setNegativeButton("Fermer", (d, w) -> cancel.run())
                .setOnCancelListener(d -> cancel.run())
                .show();
    }

    /** A note of several lines, starting from the one already written. */
    static void askNote(Context context, String note, Query query) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(context, Palette.dialogTheme());
        final EditText field = Ui.dialogField(dialog);
        field.setText(note);
        field.setHint("Note");
        field.setMinLines(3);
        dialog.setTitle("Note")
                .setView(field)
                .setPositiveButton("Enregistrer", (d, w) -> query.typed(field.getText().toString().trim()))
                .setNegativeButton("Annuler", null)
                .show();
    }

    static void askWords(Context context, Query query) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(context, Palette.dialogTheme());
        final EditText field = Ui.dialogField(dialog);
        field.setSingleLine(true);
        field.setHint("Mot ou expression");
        dialog.setTitle("Chercher dans le livre")
                .setView(field)
                .setPositiveButton("Chercher", (d, w) -> query.typed(field.getText().toString().trim()))
                .setNegativeButton("Annuler", null)
                .show();
    }

    /** A page number, for a PDF of {@code pages} pages. */
    static void askPage(Context context, int pages, Query query) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(context, Palette.dialogTheme());
        final EditText field = Ui.dialogField(dialog);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setHint("1 à " + pages);
        dialog.setTitle("Aller à la page")
                .setView(field)
                .setPositiveButton("Aller", (d, w) -> query.typed(field.getText().toString()))
                .setNegativeButton("Annuler", null)
                .show();
    }
}
