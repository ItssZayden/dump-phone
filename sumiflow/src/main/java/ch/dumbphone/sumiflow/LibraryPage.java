package ch.dumbphone.sumiflow;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;
import ch.dumbphone.core.reader.MangaPosition;
import ch.dumbphone.core.shelf.ShelfItem;
import ch.dumbphone.core.shelf.Shelving;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ShelfCard;
import ch.dumbphone.ui.ShelfView;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** SumiFlow's shelves, shown in Onde's "Lecture" tab: the books, filed, or the manga series, the last read first. */
public final class LibraryPage implements ShelfView.Host {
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
    /** The book files by their key, filled while the shelf is read. */
    private final Map<String, File> files = new ConcurrentHashMap<>();

    public LibraryPage(Activity activity, LinearLayout page) {
        this.activity = activity;
        this.page = page;
        this.store = new ReaderStore(activity);
    }

    /** The books, filed: those being read on top, the rest in folded groups. */
    public void showBooks() {
        Async.load(this::bookItems, this::renderBooks);
    }

    private void openBook(File file) {
        if (Shelf.isPdf(file)) PdfActivity.open(activity, file); else openEpub(file);
    }

    /** An EPUB of scans opens as a manga, page by page; any other is laid out as text. */
    private void openEpub(File file) {
        if (Shelf.isImageBook(activity, file)) MangaActivity.open(activity, file); else BookActivity.open(activity, file);
    }

    public void showManga() {
        show(this::series, "Copiez des manga dans le dossier Manga : un dossier par série, avec des CBZ ou des "
                + "dossiers d'images.", file -> MangaActivity.open(activity, file));
    }

    private void show(Async.Work<List<Item>> shelf, String emptyHint, Opener opener) {
        Async.load(shelf, items -> render(items, emptyHint, opener));
    }

    private List<ShelfItem> bookItems() {
        List<ShelfItem> items = new ArrayList<>();
        for (File f : Shelf.books()) items.add(bookItem(f));
        return items;
    }

    private ShelfItem bookItem(File f) {
        files.put(f.getName(), f);
        Shelf.isImageBook(activity, f); // known before the tap, which then opens at once
        String[] info = Shelf.titleAndAuthor(activity, f);
        return new ShelfItem(f.getName(), info[0], info.length > 1 ? info[1] : "",
                Shelving.collection(SumiFiles.books().getPath(), f.getPath()), Shelf.progress(store, f));
    }

    private void renderBooks(List<ShelfItem> items) {
        page.removeAllViews();
        if (items.isEmpty()) page.addView(Ui.text(activity, "Copiez des livres EPUB ou PDF dans le dossier Books du "
                + "téléphone ; un sous-dossier fait une collection.", 17, Font.REGULAR, Palette.SECONDARY));
        else new ShelfView(activity, page, "books", this).show(items, store.recent());
    }

    @Override public void open(ShelfItem item) {
        openBook(files.get(item.key));
    }

    /** A book's line says its author and how far it is; nothing more. */
    @Override public String note(ShelfItem item) {
        return "";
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
        return ShelfCard.make(activity, item.caption, item.title, item.progress, item.footer, "",
                v -> opener.open(item.file));
    }
}
