package ch.dumbphone.sumiflow;

import android.content.Context;
import android.content.SharedPreferences;
import ch.dumbphone.core.player.NaturalOrder;
import ch.dumbphone.core.reader.ComicInfo;
import ch.dumbphone.core.reader.KoreaderSidecar;
import ch.dumbphone.core.reader.MangaPages;
import ch.dumbphone.ui.Streams;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** What is on the SD card: EPUB books and PDF documents under Books/ (its subfolders are collections), manga series under Manga/ (a folder, or a lone CBZ). */
final class Shelf {
    private Shelf() {}

    static List<File> books() {
        List<File> books = new ArrayList<>();
        addBooks(books, SumiFiles.books());
        return sorted(books);
    }

    private static void addBooks(List<File> books, File folder) {
        for (File f : orEmpty(folder.listFiles())) {
            if (isCollection(f)) addBooks(books, f); else addIf(books, f, isBook(f));
        }
    }

    private static boolean isBook(File f) {
        return isPdf(f) || isEpub(f);
    }

    static boolean isEpub(File f) {
        return endsWith(f, ".epub");
    }

    /** A folder of books; KOReader's "Title.sdr" folders and hidden ones are not. */
    private static boolean isCollection(File f) {
        return f.isDirectory() && !f.getName().startsWith(".") && !f.getName().endsWith(".sdr");
    }

    static boolean isPdf(File f) {
        return endsWith(f, ".pdf");
    }

    private static boolean endsWith(File f, String ending) {
        return f.getName().toLowerCase(Locale.ROOT).endsWith(ending);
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

    /** Title and author ("PDF" for a PDF), kept so the shelf does not open every archive each time. */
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

    /**
     * An EPUB of scans, read as a manga; known once per file, as the answer reads every page. "images2": the answers
     * kept before SVG pages with a fallback counted were wrong.
     */
    static boolean isImageBook(Context context, File book) {
        return isEpub(book) && knownImageBook(context, book);
    }

    private static boolean knownImageBook(Context context, File epub) {
        SharedPreferences cache = context.getSharedPreferences("sumiflow-books", Context.MODE_PRIVATE);
        String key = "images2|" + epub.getPath() + "|" + epub.lastModified();
        if (!cache.contains(key)) cache.edit().putBoolean(key, hasImages(epub)).apply();
        return cache.getBoolean(key, false);
    }

    private static boolean hasImages(File epub) {
        try (EpubBook book = EpubBook.open(epub)) {
            return !book.images().isEmpty();
        } catch (IOException | RuntimeException unreadable) {
            return false;
        }
    }

    /**
     * The author a CBZ names in its ComicInfo.xml, kept like the books' titles; "" for none. A series in a folder
     * takes the author of its first chapter.
     */
    static String mangaAuthor(Context context, File series) {
        List<File> chapters = chapters(series);
        File first = chapters.isEmpty() ? series : chapters.get(0);
        SharedPreferences cache = context.getSharedPreferences("sumiflow-books", Context.MODE_PRIVATE);
        String key = "comic|" + first.getPath() + "|" + first.lastModified();
        if (!cache.contains(key)) cache.edit().putString(key, comicAuthor(first)).apply();
        return cache.getString(key, "");
    }

    private static String comicAuthor(File cbz) {
        try (ZipFile zip = new ZipFile(cbz)) {
            ZipEntry info = zip.getEntry(ComicInfo.ENTRY);
            return info == null ? "" : ComicInfo.writer(new String(Streams.readAll(zip.getInputStream(info)), "UTF-8"));
        } catch (IOException | RuntimeException notAZip) {
            return "";
        }
    }

    private static String read(File book) {
        if (isPdf(book)) return displayName(book) + "\tPDF";
        try (EpubBook epub = EpubBook.open(book)) {
            return epub.pack.title + "\t" + epub.pack.author;
        } catch (Exception unreadable) {
            return displayName(book) + "\t";
        }
    }

    private static List<File> sorted(List<File> files) {
        Collections.sort(files, (a, b) -> NaturalOrder.INSTANCE.compare(a.getName(), b.getName()));
        return files;
    }

    /** A file's name as shown: without its ".cbz", ".epub" or ".pdf". */
    static String displayName(File file) {
        return file.getName().replaceAll("(?i)\\.(cbz|epub|pdf)$", "");
    }

    /** listFiles() and list() answer null for a missing folder. */
    static File[] orEmpty(File[] files) {
        return files == null ? new File[0] : files;
    }

    static String[] orEmpty(String[] names) {
        return names == null ? new String[0] : names;
    }
}
