package ch.dumbphone.sumiflow;

import android.content.Context;
import android.content.SharedPreferences;
import ch.dumbphone.core.player.NaturalOrder;
import ch.dumbphone.core.reader.KoreaderSidecar;
import ch.dumbphone.core.reader.MangaPages;
import ch.dumbphone.ui.Streams;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** What is on the SD card: EPUB books under Books/, manga series under Manga/ (a folder, or a lone CBZ). */
final class Shelf {
    private Shelf() {}

    static List<File> books() {
        List<File> books = new ArrayList<>();
        for (File f : orEmpty(SumiFiles.books().listFiles())) addIf(books, f, f.getName().toLowerCase(Locale.ROOT).endsWith(".epub"));
        return sorted(books);
    }

    static List<File> series() {
        List<File> series = new ArrayList<>();
        for (File f : orEmpty(SumiFiles.manga().listFiles())) addIf(series, f, isSeries(f));
        return sorted(series);
    }

    private static boolean isSeries(File f) {
        return !f.getName().startsWith(".") && isFolderOrArchive(f);
    }

    private static boolean isFolderOrArchive(File f) {
        return f.isDirectory() || f.getName().toLowerCase(Locale.ROOT).endsWith(".cbz");
    }

    private static void addIf(List<File> list, File f, boolean wanted) {
        if (wanted) list.add(f);
    }

    /** A lone CBZ is a series of one chapter. */
    static List<File> chapters(File series) {
        return series.isDirectory() ? inFolder(series) : Collections.singletonList(series);
    }

    private static List<File> inFolder(File series) {
        List<File> chapters = new ArrayList<>();
        for (String name : MangaPages.chapters(names(series))) chapters.add(new File(series, name));
        return chapters;
    }

    /** Folder names end with a slash, as in an archive listing. */
    private static List<String> names(File folder) {
        List<String> names = new ArrayList<>();
        for (File f : orEmpty(folder.listFiles())) names.add(nameOf(f));
        return names;
    }

    private static String nameOf(File f) {
        return f.isDirectory() ? f.getName() + "/" : f.getName();
    }

    /** How far a book is read: SumiFlow's own progress, else KOReader's. */
    static double progress(ReaderStore store, File epub) {
        if (store.position(epub.getName()) != null) return store.progress(epub.getName());
        return Math.max(0, KoreaderSidecar.percentFinished(Streams.text(SumiFiles.koreaderSidecar(epub))));
    }

    /** Title and author, kept so the shelf does not open every archive each time. */
    static String[] titleAndAuthor(Context context, File epub) {
        SharedPreferences cache = context.getSharedPreferences("sumiflow-books", Context.MODE_PRIVATE);
        String key = epub.getPath() + "|" + epub.lastModified();
        String known = cache.getString(key, null);
        if (known == null) {
            known = read(epub);
            cache.edit().putString(key, known).apply();
        }
        return known.split("\t", 2);
    }

    private static String read(File epub) {
        try (EpubBook book = EpubBook.open(epub)) {
            return book.pack.title + "\t" + book.pack.author;
        } catch (Exception unreadable) {
            return epub.getName().replaceAll("\\.epub$", "") + "\t";
        }
    }

    private static List<File> sorted(List<File> files) {
        Collections.sort(files, (a, b) -> NaturalOrder.INSTANCE.compare(a.getName(), b.getName()));
        return files;
    }

    /** A series or chapter name as shown: without its ".cbz". */
    static String displayName(File seriesOrChapter) {
        return seriesOrChapter.getName().replaceAll("(?i)\\.cbz$", "");
    }

    /** listFiles() and list() answer null for a missing folder. */
    static File[] orEmpty(File[] files) {
        return files == null ? new File[0] : files;
    }

    static String[] orEmpty(String[] names) {
        return names == null ? new String[0] : names;
    }
}
