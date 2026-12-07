package ch.dumbphone.sumiflow;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.text.Html;
import android.text.TextUtils;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import ch.dumbphone.core.reader.BookStats;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.FontSpan;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Streams;
import ch.dumbphone.ui.Ui;
import java.util.TimeZone;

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

    /** What the reader calls a place of the book, from 0 to 1. */
    interface Place {
        String at(double fraction);
    }

    /** The text typed (maybe empty) and the place on the slider, from 0 to 1. */
    interface Chosen {
        void at(String typed, double slid);
    }

    /** Steps of the slider over the whole book. */
    private static final int STEPS = 1000;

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

    /** A menu: each label runs its action. */
    static void menu(Context context, String[] labels, Runnable... actions) {
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setItems(labels, (d, which) -> actions[which].run())
                .show();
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

    /** « Aller à » : a slider over the whole book, which names the place it shows, or a page or share typed. */
    static void place(Context context, double now, int pages, Place label, Chosen chosen) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(context, Palette.dialogTheme());
        Context themed = dialog.getContext();
        LinearLayout box = Ui.column(themed);
        int pad = Ui.dp(themed, 20);
        box.setPadding(pad, pad / 2, pad, 0);
        TextView where = new TextView(themed);
        where.setTextSize(16);
        SeekBar slider = slider(themed, now, fraction -> where.setText(label.at(fraction)));
        EditText field = new EditText(themed);
        field.setSingleLine(true);
        field.setHint("Page (1 à " + pages + ") ou 42 %");
        box.addView(where, Ui.matchWidth());
        box.addView(slider, Ui.matchWidth());
        box.addView(field, Ui.matchWidth());
        dialog.setTitle("Aller à")
                .setView(box)
                .setPositiveButton("Aller", (d, w) -> chosen.at(field.getText().toString(), share(slider)))
                .setNegativeButton("Annuler", null)
                .show();
    }

    private interface Moved {
        void to(double fraction);
    }

    /** Set at {@code now}; each move, and the start, says where it is. */
    private static SeekBar slider(Context context, double now, Moved moved) {
        SeekBar slider = new SeekBar(context);
        slider.setMax(STEPS);
        slider.setProgress((int) Math.round(now * STEPS));
        moved.to(share(slider));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean byUser) {
                moved.to(share(bar));
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}

            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        return slider;
    }

    private static double share(SeekBar slider) {
        return slider.getProgress() / (double) STEPS;
    }

    /** A note read over the page; « Aller à la note » leaves the page for it, and « Retour » comes back. */
    static void note(Context context, String text, Runnable go) {
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setTitle("Note")
                .setMessage(text)
                .setPositiveButton("Fermer", null)
                .setNeutralButton("Aller à la note", (d, w) -> go.run())
                .show();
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

    /**
     * A word's definitions, in SumiFlow's colours and fonts: the word in the book's serif, each dictionary's name in
     * the accent colour. "Surligner…" keeps the word as the start of a highlight, anything else lets it go.
     */
    static void definition(Context context, String word, String html, Runnable highlight, Runnable cancel,
                           Runnable more) {
        SumiDialog dialog = new SumiDialog(context, word.trim());
        dialog.text(themed(context, Html.fromHtml(html)));
        dialog.button("Plus…", () -> {
            cancel.run();
            more.run();
        }).button("Fermer", cancel).button("Surligner…", highlight).onCancel(cancel).show();
    }

    /** The bold of the page, the dictionaries' names, becomes the accent colour in Inter, a little smaller. */
    private static CharSequence themed(Context context, Spanned page) {
        SpannableStringBuilder text = new SpannableStringBuilder(page);
        for (StyleSpan bold : text.getSpans(0, text.length(), StyleSpan.class)) {
            if (bold.getStyle() == Typeface.BOLD) accent(context, text, bold);
        }
        return text;
    }

    private static void accent(Context context, SpannableStringBuilder text, StyleSpan bold) {
        int start = text.getSpanStart(bold), end = text.getSpanEnd(bold);
        text.removeSpan(bold);
        int flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
        text.setSpan(new FontSpan(Font.MEDIUM.typeface(context)), start, end, flags);
        text.setSpan(new ForegroundColorSpan(Palette.ACCENT), start, end, flags);
        text.setSpan(new RelativeSizeSpan(0.85f), start, end, flags);
    }

    /** Some text to read, and « Fermer ». */
    /** From SumiFlow's reading log only: KOReader's time is not in it. */
    static void stats(Context context, String key) {
        BookStats stats = BookStats.of(Streams.text(SumiFiles.log()), key, TimeZone.getDefault());
        text(context, "Statistiques de lecture", TextUtils.join("\n", stats.lines(System.currentTimeMillis())));
    }

    static void text(Context context, String title, String text) {
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setTitle(title)
                .setMessage(text)
                .setPositiveButton("Fermer", null)
                .show();
    }

    /** A note of several lines, starting from the one already written. */
    static void askNote(Context context, String note, Query query) {
        ask(context, "Note", "Enregistrer", field -> {
            field.setText(note);
            field.setHint("Note");
            field.setMinLines(3);
        }, query);
    }

    static void askWords(Context context, Query query) {
        ask(context, "Chercher dans le livre", "Chercher", field -> {
            field.setSingleLine(true);
            field.setHint("Mot ou expression");
        }, query);
    }

    /** KOReader's « Aller à la page »: a page of the book or a share of it, typed. */
    static void askPageOrShare(Context context, int pages, Query query) {
        ask(context, "Aller à la page", "Aller", field -> {
            field.setSingleLine(true);
            field.setHint("Page (1 à " + pages + ") ou 42 %");
        }, query);
    }

    /** A word for the dictionaries or Wikipédia, typed. */
    static void askLookUp(Context context, String title, Query query) {
        ask(context, title, "Rechercher", field -> {
            field.setSingleLine(true);
            field.setHint("Mot ou expression");
        }, query);
    }

    /** A page number, for a PDF of {@code pages} pages. */
    static void askPage(Context context, int pages, Query query) {
        ask(context, "Aller à la page", "Aller", field -> {
            field.setSingleLine(true);
            field.setInputType(InputType.TYPE_CLASS_NUMBER);
            field.setHint("1 à " + pages);
        }, query);
    }

    private interface FieldSetup {
        void apply(EditText field);
    }

    /** A dialog with one text field; what is typed, trimmed, goes to {@code query}. */
    private static void ask(Context context, String title, String button, FieldSetup setup, Query query) {
        AlertDialog.Builder dialog = new AlertDialog.Builder(context, Palette.dialogTheme());
        final EditText field = Ui.dialogField(dialog);
        setup.apply(field);
        dialog.setTitle(title)
                .setView(field)
                .setPositiveButton(button, (d, w) -> query.typed(field.getText().toString().trim()))
                .setNegativeButton("Annuler", null)
                .show();
    }
}
