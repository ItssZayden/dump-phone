package ch.dumbphone.launcher;

import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.backup.Backup;
import ch.dumbphone.core.launcher.HomeQuote;
import ch.dumbphone.core.launcher.QuoteSize;
import ch.dumbphone.core.theme.Accent;
import ch.dumbphone.core.theme.Base;
import ch.dumbphone.core.theme.ThemeChoice;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Tabs;
import ch.dumbphone.ui.ThemeStore;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.IOException;
import java.util.List;

/** Theme, accent colour, home quote and backups. Changes apply at once to all three apps. */
public class SettingsActivity extends ThemedActivity {
    private Store store;
    private ThemeChoice current;
    private LinearLayout page;
    private Tabs sizes;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        current = ThemeStore.read();
        page = Ui.scrollingPage(this);
        page.addView(Ui.largeTitle(this, "Réglages"));
        page.addView(Ui.caption(this, "Thème"));
        page.addView(Ui.gap(this, 8));
        page.addView(themeTiles(), Ui.matchWidth());
        page.addView(Ui.gap(this, 24));
        page.addView(Ui.caption(this, "Couleur d'accent"));
        page.addView(Ui.gap(this, 12));
        page.addView(accentRow(), Ui.matchWidth());
        page.addView(Ui.gap(this, 28));
        page.addView(Ui.caption(this, "Citation de l'accueil"));
        page.addView(Ui.gap(this, 8));
        page.addView(quoteCard(), Ui.matchWidth());
        page.addView(Ui.gap(this, 12));
        sizes = Tabs.of(this, this::saveQuoteSize, QuoteSize.PETITE.title, QuoteSize.MOYENNE.title, QuoteSize.GRANDE.title);
        sizes.select(store.quoteSize().ordinal());
        page.addView(sizes, Ui.matchWidth());
        page.addView(Ui.gap(this, 28));
        page.addView(Ui.caption(this, "Sauvegarde"));
        page.addView(Ui.gap(this, 8));
        page.addView(Ui.text(this, "Réglages, journal de lecture, cartes d'Apprendre et podcasts, dans Sauvegardes/ "
                + "sur la carte SD. Une sauvegarde est faite chaque jour au retour sur l'accueil. Les " + Backup.KEEP
                + " dernières sauvegardes restent.", 14, Font.REGULAR,
                Palette.SECONDARY));
        page.addView(Ui.gap(this, 8));
        page.addView(Ui.primaryButton(this, "Sauvegarder maintenant", v -> work(Backups::saveNow)), Ui.matchWidth());
        page.addView(Ui.gap(this, 8));
        page.addView(Ui.actionButton(this, "Restaurer une sauvegarde", v -> chooseArchive()), Ui.matchWidth());
    }

    private void work(Async.Work<String> backup) {
        Async.load(backup, this::toast);
    }

    private void chooseArchive() {
        List<String> archives = Backups.archives();
        if (archives.isEmpty()) toast("Pas encore de sauvegarde");
        else listArchives(archives);
    }

    private void listArchives(List<String> archives) {
        String[] labels = Backup.labels(archives).toArray(new String[0]);
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Restaurer une sauvegarde")
                .setItems(labels, (d, which) -> confirmRestore(archives.get(which), labels[which]))
                .show();
    }

    /** The data now is saved first, so a restore can be undone with the sauvegarde made just before. */
    private void confirmRestore(String archive, String label) {
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Restaurer la sauvegarde du " + label + " ?")
                .setMessage("Les données actuelles sont d'abord sauvegardées, puis remplacées par celles de "
                        + "cette sauvegarde.")
                .setPositiveButton("Restaurer", (d, w) -> restore(archive))
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void restore(String archive) {
        Async.load(() -> Backups.restore(archive), this::restored);
    }

    /** The home screen's settings come back at once: a new store takes them from the copy put back. */
    private void restored(String text) {
        toast(text);
        store = new Store(this);
        recreate();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private void saveQuoteSize() {
        store.setQuoteSize(QuoteSize.values()[sizes.selected()]);
    }

    /** One tile per theme, side by side: "Aa" in the theme's own colours over its name. */
    private View themeTiles() {
        View[] tiles = new View[Base.values().length];
        for (Base base : Base.values()) tiles[base.ordinal()] = themeTile(base);
        return Ui.row(this, tiles);
    }

    private View themeTile(final Base base) {
        LinearLayout tile = Ui.column(this);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView preview = Ui.text(this, "Aa", 22, Font.BOLD, base.label);
        preview.setGravity(Gravity.CENTER);
        preview.setBackground(framed(base.background, base == current.base ? Palette.ACCENT : Palette.TERTIARY));
        tile.addView(preview, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64)));
        TextView name = Ui.text(this, base.title, 12, Font.MEDIUM, Palette.LABEL);
        name.setPadding(0, Ui.dp(this, 6), 0, 0);
        tile.addView(name);
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                save(new ThemeChoice(base, current.accent));
            }
        });
        return tile;
    }

    /** A rounded square with a border: thick in the accent for the chosen theme. */
    private GradientDrawable framed(int fill, int border) {
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(fill);
        frame.setCornerRadius(Ui.dp(this, 14));
        frame.setStroke(Ui.dp(this, border == Palette.ACCENT ? 2 : 1), border);
        return frame;
    }

    private View accentRow() {
        LinearLayout row = new LinearLayout(this);
        for (final Accent accent : Accent.values()) {
            View dot = swatch(accent.color(current.base), ringColour(accent), 36);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    save(new ThemeChoice(current.base, accent));
                }
            });
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, Ui.dp(this, 36), 1f);
            cell.gravity = Gravity.CENTER;
            FrameCell frame = new FrameCell(this, dot);
            row.addView(frame, cell);
        }
        return row;
    }

    /** The chosen accent wears a ring in the text colour. */
    private int ringColour(Accent accent) {
        return accent == current.accent ? Palette.LABEL : 0;
    }

    private View swatch(int fill, int ring, int sizeDp) {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(fill);
        circle.setStroke(Ui.dp(this, 3), ring);
        View view = new View(this);
        view.setBackground(circle);
        int size = Ui.dp(this, sizeDp);
        view.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        return view;
    }

    private View quoteCard() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        int pad = Ui.dp(this, 18);
        card.setPadding(pad, pad, pad, pad);
        card.addView(Ui.text(this, quotePreview(), 15, Font.REGULAR, Palette.SECONDARY));
        card.addView(Ui.gap(this, 12));
        card.addView(Ui.text(this, "Modifier", 15, Font.MEDIUM, Palette.ACCENT));
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                QuoteEditor.show(SettingsActivity.this, store, new Runnable() {
                    @Override public void run() {
                        recreate();
                    }
                });
            }
        });
        return card;
    }

    private String quotePreview() {
        return HomeQuote.describe(store.quote());
    }

    private void save(ThemeChoice choice) {
        try {
            ThemeStore.write(choice);
            recreate();
        } catch (IOException e) {
            toast("Thème non enregistré : " + e.getMessage());
        }
    }

    /** Centres a fixed-size dot inside an equal share of the row. */
    private static final class FrameCell extends android.widget.FrameLayout {
        FrameCell(android.content.Context context, View child) {
            super(context);
            addView(child, new LayoutParams(child.getLayoutParams().width, child.getLayoutParams().height,
                    Gravity.CENTER));
        }
    }
}
