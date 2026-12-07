package ch.dumbphone.sumiflow;

import ch.dumbphone.core.reader.EpubPackage;
import ch.dumbphone.core.reader.HtmlText;
import ch.dumbphone.core.reader.ImagePages;
import ch.dumbphone.core.reader.TableOfContents;
import ch.dumbphone.core.reader.TocEntry;
import ch.dumbphone.ui.Streams;
import java.io.Closeable;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** An open EPUB archive: its package, table of contents, the size of each chapter, and any file inside it. */
final class EpubBook implements Closeable {
    /** Reads one kind of table of contents. */
    private interface TocReader {
        List<TocEntry> read(InputStream in, String path) throws IOException;
    }

    final EpubPackage pack;
    /** Empty when the book has none, or it cannot be read. */
    final List<TocEntry> toc;
    /** Uncompressed size of each chapter, to weigh progress through the book. */
    final long[] sizes;
    private final ZipFile zip;

    private EpubBook(ZipFile zip, EpubPackage pack) {
        this.zip = zip;
        this.pack = pack;
        this.toc = readToc(zip, pack);
        this.sizes = new long[pack.spine.size()];
        for (int i = 0; i < sizes.length; i++) sizes[i] = sizeOf(zip.getEntry(pack.spine.get(i)));
    }

    /** The NCX file first, as most books have one; else the EPUB 3 navigation page. */
    private static List<TocEntry> readToc(ZipFile zip, EpubPackage pack) {
        List<TocEntry> ncx = toc(zip, pack.ncx, TableOfContents::fromNcx);
        return ncx.isEmpty() ? toc(zip, pack.nav, TableOfContents::fromNav) : ncx;
    }

    private static List<TocEntry> toc(ZipFile zip, String path, TocReader reader) {
        return path == null ? Collections.<TocEntry>emptyList() : readOrEmpty(zip, path, reader);
    }

    private static List<TocEntry> readOrEmpty(ZipFile zip, String path, TocReader reader) {
        try (InputStream in = open(zip, path)) {
            return reader.read(in, path);
        } catch (IOException | RuntimeException unreadable) {
            return Collections.emptyList();
        }
    }

    private static long sizeOf(ZipEntry entry) {
        return entry == null ? 0 : Math.max(1, entry.getSize());
    }

    static EpubBook open(File file) throws IOException {
        ZipFile zip = new ZipFile(file);
        try {
            return new EpubBook(zip, readPackage(zip));
        } catch (IOException | RuntimeException e) {
            zip.close();
            throw e;
        }
    }

    private static EpubPackage readPackage(ZipFile zip) throws IOException {
        String opf;
        try (InputStream container = open(zip, "META-INF/container.xml")) {
            opf = EpubPackage.rootfile(container);
        }
        try (InputStream in = open(zip, opf)) {
            return EpubPackage.parse(in, opf);
        }
    }

    InputStream open(String path) throws IOException {
        return open(zip, path);
    }

    private static InputStream open(ZipFile zip, String path) throws IOException {
        ZipEntry entry = zip.getEntry(path);
        if (entry == null) throw new FileNotFoundException(path);
        return zip.getInputStream(entry);
    }

    String text(String path) throws IOException {
        try (InputStream in = open(path)) {
            return new String(Streams.readAll(in), "UTF-8");
        }
    }

    /** Characters of text in each chapter, to guess its pages; reads every chapter, so not on the main thread. */
    long[] letters() {
        long[] letters = new long[sizes.length];
        for (int i = 0; i < letters.length; i++) letters[i] = lettersOf(pack.spine.get(i));
        return letters;
    }

    private long lettersOf(String path) {
        return HtmlText.letters(textOrEmpty(path));
    }

    /** A chapter that cannot be read has no text; nor has any, once the book is closed. */
    private String textOrEmpty(String path) {
        try {
            return text(path);
        } catch (IOException | RuntimeException unreadable) {
            return "";
        }
    }

    /** A manga of scans: the image of each page, in reading order; empty for a book of text. Reads every page. */
    List<String> images() {
        List<String> texts = new ArrayList<>();
        for (String path : pack.spine) texts.add(textOrEmpty(path));
        return ImagePages.of(pack.spine, texts);
    }

    @Override public void close() throws IOException {
        zip.close();
    }
}
