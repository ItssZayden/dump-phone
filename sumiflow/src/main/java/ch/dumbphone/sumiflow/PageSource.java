package ch.dumbphone.sumiflow;

import ch.dumbphone.core.reader.MangaPages;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The pages of one manga chapter: images in a CBZ archive or in a folder, in natural order; or the scans of an EPUB,
 * in the book's order.
 */
abstract class PageSource implements Closeable {
    final List<String> pages;
    /** As manga are read, unless an EPUB says its pages turn from left to right. */
    final boolean rightToLeft;
    /** The book's title, or the chapter's name. */
    final String title;

    private PageSource(List<String> pages, boolean rightToLeft, String title) {
        this.pages = pages;
        this.rightToLeft = rightToLeft;
        this.title = title;
    }

    abstract InputStream open(int index) throws IOException;

    /** Who made it, when the file says so; "". */
    String author() {
        return "";
    }

    static PageSource of(File chapter) throws IOException {
        return Shelf.isEpub(chapter) ? new Scans(EpubBook.open(chapter), chapter) : images(chapter);
    }

    private static PageSource images(File chapter) throws IOException {
        return chapter.isDirectory() ? new Folder(chapter) : new Archive(new ZipFile(chapter), chapter);
    }

    /** An EPUB of scans: one image a page. Empty for a book of text. */
    private static final class Scans extends PageSource {
        private final EpubBook book;

        Scans(EpubBook book, File file) {
            super(book.images(), book.pack.rightToLeft, titleOr(book.pack.title, file));
            this.book = book;
        }

        private static String titleOr(String title, File file) {
            return title.isEmpty() ? Shelf.displayName(file) : title;
        }

        @Override InputStream open(int index) throws IOException {
            return book.open(pages.get(index));
        }

        @Override String author() {
            return book.pack.author;
        }

        @Override public void close() throws IOException {
            book.close();
        }
    }

    private static final class Archive extends PageSource {
        private final ZipFile zip;

        Archive(ZipFile zip, File file) {
            super(MangaPages.images(names(zip)), true, Shelf.displayName(file));
            this.zip = zip;
        }

        private static List<String> names(ZipFile zip) {
            List<String> names = new ArrayList<>();
            for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) names.add(e.nextElement().getName());
            return names;
        }

        @Override InputStream open(int index) throws IOException {
            return zip.getInputStream(zip.getEntry(pages.get(index)));
        }

        @Override public void close() throws IOException {
            zip.close();
        }
    }

    private static final class Folder extends PageSource {
        private final File folder;

        Folder(File folder) {
            super(MangaPages.images(names(folder)), true, Shelf.displayName(folder));
            this.folder = folder;
        }

        private static List<String> names(File folder) {
            List<String> names = new ArrayList<>();
            for (String name : Shelf.orEmpty(folder.list())) names.add(name);
            return names;
        }

        @Override InputStream open(int index) {
            try {
                return new FileInputStream(new File(folder, pages.get(index)));
            } catch (IOException e) {
                throw new IllegalStateException("page disparue : " + pages.get(index), e);
            }
        }

        @Override public void close() {
            // nothing held open
        }
    }
}
