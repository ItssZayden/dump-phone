package ch.dumbphone.sumiflow;

import android.os.Environment;
import ch.dumbphone.core.reader.HighlightsExport;
import ch.dumbphone.core.reader.ReadingLog;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Where SumiFlow's books, PDF documents, manga and reading log live on the SD card. */
public final class SumiFiles {
    private SumiFiles() {}

    static File books() {
        return new File(Environment.getExternalStorageDirectory(), "Books");
    }

    static File manga() {
        return new File(Environment.getExternalStorageDirectory(), "Manga");
    }

    /** One StarDict dictionary per subfolder. */
    static File dictionaries() {
        return new File(Environment.getExternalStorageDirectory(), "Dictionnaires");
    }

    /** The reading log, also read by Onde's journal. */
    public static File log() {
        return new File(Environment.getExternalStorageDirectory(), ReadingLog.FILE);
    }

    /** KOReader's notes about a book: "Title.sdr/metadata.epub.lua" next to "Title.epub", ".pdf.lua" for a PDF. */
    static File koreaderSidecar(File book) {
        String name = book.getName();
        int dot = name.lastIndexOf('.');
        return new File(book.getParentFile(), name.substring(0, dot) + ".sdr/metadata" + name.substring(dot) + ".lua");
    }

    /** A book's highlights and notes as a Markdown file, under Books/Notes, named after the book's file. */
    static File notesExport(File book) {
        return new File(books(), "Notes/" + HighlightsExport.fileName(book.getName()));
    }

    /** Closes an archive that was only read; nothing is lost if closing fails. */
    static void close(java.io.Closeable open) {
        if (open != null) closeOpen(open);
    }

    private static void closeOpen(java.io.Closeable open) {
        try {
            open.close();
        } catch (IOException ignored) {
            // it was only read
        }
    }

    /** Adds to the end of the file; a full or missing card only loses this line. */
    static void append(File file, String text) {
        write(file, text, true);
    }

    /** Puts {@code text} in place of what the file held. */
    static void replace(File file, String text) {
        write(file, text, false);
    }

    private static void write(File file, String text, boolean atTheEnd) {
        file.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(file, atTheEnd)) {
            out.write(text.getBytes("UTF-8"));
        } catch (IOException ignored) {
            // the reading goes on; only this line or this copy is missing
        }
    }
}
