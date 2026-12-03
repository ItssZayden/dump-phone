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

/** The pages of one manga chapter: images in a CBZ archive or in a folder, in natural order. */
abstract class PageSource implements Closeable {
    final List<String> pages;

    private PageSource(List<String> names) {
        this.pages = MangaPages.images(names);
    }

    abstract InputStream open(int index) throws IOException;

    static PageSource of(File chapter) throws IOException {
        return chapter.isDirectory() ? new Folder(chapter) : new Archive(new ZipFile(chapter));
    }

    private static final class Archive extends PageSource {
        private final ZipFile zip;

        Archive(ZipFile zip) {
            super(names(zip));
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
            super(names(folder));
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
