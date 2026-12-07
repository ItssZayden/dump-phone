package ch.dumbphone.sumiflow;

import ch.dumbphone.core.reader.CbzNames;
import ch.dumbphone.core.reader.ComicInfo;
import ch.dumbphone.core.reader.MangaSeries;
import ch.dumbphone.ui.Streams;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * An EPUB of scans copied as a CBZ into Manga/: its images in reading order, numbered 001, 002…, not compressed
 * again (they are JPEG or PNG already). The EPUB stays as it is; an existing CBZ is never overwritten.
 */
final class CbzExport {
    private CbzExport() {}

    /** What to tell the reader once the export is over, made or failed. */
    static String report(File epub) {
        try {
            return "Exporté : Manga/" + export(epub).getName();
        } catch (IOException | RuntimeException failed) {
            return "Export impossible : " + failed.getMessage();
        }
    }

    /** The CBZ made; reads and writes the whole book, so not on the main thread. */
    static File export(File epub) throws IOException {
        File folder = SumiFiles.manga();
        folder.mkdirs();
        try (PageSource scans = PageSource.of(epub)) {
            if (scans.pages.isEmpty()) throw new IOException("pas d'images : " + epub.getName());
            File target = new File(folder, CbzNames.free(CbzNames.file(scans.title), taken(folder)));
            return written(scans, target, new File(folder, "." + target.getName() + ".part"));
        }
    }

    private static HashSet<String> taken(File folder) {
        return new HashSet<>(Arrays.asList(Shelf.orEmpty(folder.list())));
    }

    /** Written under a hidden name first, so a half-made CBZ never shows on the shelf. */
    private static File written(PageSource scans, File target, File part) throws IOException {
        try {
            write(scans, part);
            if (!part.renameTo(target)) throw new IOException("renommage impossible : " + target);
            return target;
        } finally {
            part.delete();
        }
    }

    private static void write(PageSource scans, File part) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(part)))) {
            zip.setLevel(Deflater.NO_COMPRESSION);
            info(scans, zip);
            for (int i = 0; i < scans.pages.size(); i++) copy(scans, i, zip);
        }
    }

    /** Title, series and author, so the manga shelf can file the CBZ as the books are. */
    private static void info(PageSource scans, ZipOutputStream zip) throws IOException {
        zip.putNextEntry(new ZipEntry(ComicInfo.ENTRY));
        zip.write(ComicInfo.xml(scans.title, MangaSeries.of(scans.title), scans.author()).getBytes("UTF-8"));
        zip.closeEntry();
    }

    private static void copy(PageSource scans, int index, ZipOutputStream zip) throws IOException {
        zip.putNextEntry(new ZipEntry(CbzNames.entry(index, scans.pages.size(), scans.pages.get(index))));
        try (InputStream in = scans.open(index)) {
            Streams.copy(in, zip);
        }
        zip.closeEntry();
    }
}
