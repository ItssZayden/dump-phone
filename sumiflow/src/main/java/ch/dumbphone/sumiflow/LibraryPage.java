package ch.dumbphone.sumiflow;

import android.app.Activity;
import android.widget.LinearLayout;
import android.widget.Toast;
import ch.dumbphone.core.reader.MangaPosition;
import ch.dumbphone.core.reader.MangaSeries;
import ch.dumbphone.core.shelf.ShelfItem;
import ch.dumbphone.core.shelf.Shelving;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ShelfView;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SumiFlow's shelves, shown in Onde's "Lecture" tab: the books, and the manga series, each filed by state, author
 * and collection (series for manga), with a search field. A long press on a card opens its menu.
 */
public final class LibraryPage implements ShelfView.Host {
    private final Activity activity;
    private final LinearLayout page;
    private final ReaderStore store;
    /** The book files by their key, filled while the shelf is read. */
    private final Map<String, File> files = new ConcurrentHashMap<>();
    private final MangaShelf manga = new MangaShelf();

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
        render(items, "Copiez des livres EPUB ou PDF dans le dossier Books du téléphone ; un sous-dossier fait une "
                + "collection.", new ShelfView(activity, page, "books", this).onHold(this::bookMenu));
    }

    private void render(List<ShelfItem> items, String emptyHint, ShelfView shelf) {
        page.removeAllViews();
        if (items.isEmpty()) page.addView(Ui.text(activity, emptyHint, 17, Font.REGULAR, Palette.SECONDARY));
        else shelf.show(items, store.recent());
    }

    @Override public void open(ShelfItem item) {
        openBook(files.get(item.key));
    }

    /** A book's line says its author and how far it is; nothing more. */
    @Override public String note(ShelfItem item) {
        return "";
    }

    /** An EPUB of scans can also be copied as a CBZ into Manga/. */
    private void bookMenu(ShelfItem item) {
        File file = files.get(item.key);
        if (Shelf.isImageBook(activity, file)) BookDialogs.menu(activity, new String[] {"Marquer comme non lu",
                "Exporter en CBZ"}, () -> forget(item.key, this::showBooks), () -> exportCbz(file));
        else BookDialogs.menu(activity, new String[] {"Marquer comme non lu"}, () -> forget(item.key, this::showBooks));
    }

    /** Back to « Pas commencé »; the reading log keeps the time spent on it. */
    private void forget(String key, Runnable showAgain) {
        store.forget(key);
        showAgain.run();
    }

    private void exportCbz(File epub) {
        toast("Export en CBZ…");
        Async.load(() -> CbzExport.report(epub), this::toast);
    }

    private void toast(String text) {
        Toast.makeText(activity, text, Toast.LENGTH_LONG).show();
    }

    public void showManga() {
        Async.load(manga::items, items -> render(items, "Copiez des manga dans le dossier Manga : un dossier par "
                + "série, avec des CBZ ou des dossiers d'images.", new ShelfView(activity, page, "manga", manga)
                .named("État", "Auteur", "Série").onHold(manga::menu)));
    }

    /** The manga series, filed as the books: by state, by author (from ComicInfo.xml) or by series. */
    private final class MangaShelf implements ShelfView.Host {
        private final Map<String, File> series = new ConcurrentHashMap<>();

        List<ShelfItem> items() {
            List<ShelfItem> items = new ArrayList<>();
            for (File f : Shelf.series()) items.add(item(f));
            return items;
        }

        private ShelfItem item(File f) {
            String key = "manga:" + f.getName();
            series.put(key, f);
            String title = Shelf.displayName(f);
            return new ShelfItem(key, title, Shelf.mangaAuthor(activity, f), MangaSeries.of(title), store.progress(key));
        }

        @Override public void open(ShelfItem item) {
            MangaActivity.open(activity, series.get(item.key));
        }

        /** « Chapitre 2 sur 5 », or « Pas commencé ». */
        @Override public String note(ShelfItem item) {
            return MangaPosition.status(store.position(item.key), Shelf.chapters(series.get(item.key)).size());
        }

        void menu(ShelfItem item) {
            BookDialogs.menu(activity, new String[] {"Marquer comme non lu"}, () -> forget(item.key, LibraryPage.this::showManga));
        }
    }
}
