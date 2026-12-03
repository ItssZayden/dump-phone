package ch.dumbphone.journal;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Environment;
import ch.dumbphone.core.journal.Book;
import ch.dumbphone.core.journal.PageRead;
import ch.dumbphone.ui.Streams;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Reads KOReader's statistics database, from a copy so KOReader's own file is never locked. */
final class KoreaderStats {
    final List<Book> books = new ArrayList<>();
    final List<PageRead> reads = new ArrayList<>();

    private KoreaderStats() {}

    static File source() {
        return new File(Environment.getExternalStorageDirectory(), "koreader/settings/statistics.sqlite3");
    }

    /** Empty when KOReader has not recorded anything, or its file cannot be read. */
    static KoreaderStats loadOrEmpty(Context context) {
        try {
            return load(context);
        } catch (IOException | RuntimeException unreadable) {
            return new KoreaderStats();
        }
    }

    private static KoreaderStats load(Context context) throws IOException {
        if (!source().exists()) return new KoreaderStats();
        File copy = new File(context.getCacheDir(), "statistics.sqlite3");
        copy(source(), copy);
        SQLiteDatabase db = SQLiteDatabase.openDatabase(copy.getPath(), null, SQLiteDatabase.OPEN_READONLY);
        try {
            KoreaderStats stats = new KoreaderStats();
            stats.readBooks(db);
            stats.readPages(db);
            return stats;
        } finally {
            db.close();
        }
    }

    private void readBooks(SQLiteDatabase db) {
        try (Cursor c = db.rawQuery("SELECT id, title, authors, pages FROM book", null)) {
            while (c.moveToNext()) books.add(new Book(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3)));
        }
    }

    private void readPages(SQLiteDatabase db) {
        try (Cursor c = db.rawQuery("SELECT id_book, page, start_time, duration FROM page_stat_data", null)) {
            while (c.moveToNext()) reads.add(new PageRead(c.getLong(0), c.getInt(1), c.getLong(2), c.getInt(3)));
        }
    }

    private static void copy(File from, File to) throws IOException {
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            Streams.copy(in, out);
        }
    }
}
