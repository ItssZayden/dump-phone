package ch.dumbphone.sumiflow;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;
import ch.dumbphone.core.reader.MangaPosition;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** SumiFlow's shelves, shown in Onde's "Lecture" tab: the books, or the manga series, the last read first. */
public final class LibraryPage {
    /** One card on a shelf. */
    private static final class Item {
        final File file;
        final String key;
        final String caption;
        final String title;
        final String footer;
        final double progress;

        Item(File file, String key, String caption, String title, String footer, double progress) {
            this.file = file;
            this.key = key;
            this.caption = caption;
            this.title = title;
            this.footer = footer;
            this.progress = progress;
        }
    }

    private interface Opener {
        void open(File file);
    }

    private final Activity activity;
    private final LinearLayout page;
    private final ReaderStore store;

    public LibraryPage(Activity activity, LinearLayout page) {
        this.activity = activity;
        this.page = page;
        this.store = new ReaderStore(activity);
    }

    public void showBooks() {
        show(this::books, "Copiez des livres EPUB ou PDF dans le dossier Books du téléphone.", this::openBook);
    }

    private void openBook(File file) {
        if (Shelf.isPdf(file)) PdfActivity.open(activity, file); else BookActivity.open(activity, file);
    }

    public void showManga() {
        show(this::series, "Copiez des manga dans le dossier Manga : un dossier par série, avec des CBZ ou des "
                + "dossiers d'images.", file -> MangaActivity.open(activity, file));
    }

    private void show(Async.Work<List<Item>> shelf, String emptyHint, Opener opener) {
        Async.load(shelf, items -> render(items, emptyHint, opener));
    }

    private List<Item> books() {
        List<Item> items = new ArrayList<>();
        for (File f : Shelf.books()) items.add(book(f));
        return lastFirst(items);
    }

    private Item book(File f) {
        String[] info = Shelf.titleAndAuthor(activity, f);
        double progress = Shelf.progress(store, f);
        String author = info.length > 1 ? info[1] : "";
        return new Item(f, f.getName(), author.toUpperCase(Locale.FRENCH), info[0], Math.round(progress * 100) + " %",
                progress);
    }

    private List<Item> series() {
        List<Item> items = new ArrayList<>();
        for (File f : Shelf.series()) items.add(series(f));
        return lastFirst(items);
    }

    private Item series(File f) {
        String key = "manga:" + f.getName();
        return new Item(f, key, "MANGA", Shelf.displayName(f),
                MangaPosition.status(store.position(key), Shelf.chapters(f).size()), store.progress(key));
    }

    private List<Item> lastFirst(List<Item> items) {
        String last = store.last();
        for (int i = 0; i < items.size(); i++) moveFirstIf(items, i, items.get(i).key.equals(last));
        return items;
    }

    private static void moveFirstIf(List<Item> items, int index, boolean last) {
        if (last) items.add(0, items.remove(index));
    }

    private void render(List<Item> items, String emptyHint, Opener opener) {
        page.removeAllViews();
        if (items.isEmpty()) page.addView(Ui.text(activity, emptyHint, 17, Font.REGULAR, Palette.SECONDARY));
        addCards(items, opener);
    }

    private void addCards(List<Item> items, Opener opener) {
        for (Item item : items) {
            page.addView(card(item, opener), Ui.matchWidth());
            page.addView(Ui.gap(activity, 10));
        }
    }

    private View card(final Item item, final Opener opener) {
        LinearLayout card = Ui.column(activity);
        card.setBackground(Ui.card(activity));
        int pad = Ui.dp(activity, 18);
        card.setPadding(pad, pad, pad, pad);
        card.addView(Ui.text(activity, item.caption, 12, Font.MEDIUM, Palette.ACCENT));
        card.addView(Ui.gap(activity, 6));
        card.addView(Ui.text(activity, item.title, 20, Font.BOLD, Palette.LABEL));
        card.addView(Ui.gap(activity, 14));
        ProgressLine line = new ProgressLine(activity);
        line.setProgress(item.progress);
        card.addView(line, Ui.matchWidth());
        card.addView(Ui.gap(activity, 8));
        card.addView(Ui.text(activity, item.footer, 13, Font.MEDIUM, Palette.SECONDARY));
        card.setOnClickListener(v -> opener.open(item.file));
        return card;
    }
}
