package ch.dumbphone.launcher;

import android.os.Environment;
import ch.dumbphone.core.notes.NoteOrder;
import ch.dumbphone.core.notes.NoteRef;
import ch.dumbphone.core.notes.Trash;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Notes are plain .txt files in the SD card's Notes folder. Deleted notes move to Notes/.corbeille, their
 * deletion time in their name, and are erased after thirty days.
 */
final class NoteFiles {
    private static final FilenameFilter TEXT = (dir, name) -> name.endsWith(".txt");

    private NoteFiles() {}

    static File folder() {
        return new File(Environment.getExternalStorageDirectory(), "Notes");
    }

    private static File trashFolder() {
        return new File(folder(), ".corbeille");
    }

    /** Pinned notes first, then the most recently changed. */
    static List<File> all(Set<String> pinned) {
        List<NoteRef> refs = new ArrayList<>();
        for (File f : list(folder())) refs.add(new NoteRef(f.getName(), f.lastModified()));
        return files(folder(), NoteOrder.sort(refs, pinned));
    }

    /** The trash, most recently deleted first; notes past thirty days are erased on the way. */
    static List<File> trashed() {
        long now = System.currentTimeMillis();
        List<NoteRef> refs = new ArrayList<>();
        for (File f : list(trashFolder())) keepIfRecent(refs, f, now);
        return files(trashFolder(), NoteOrder.sort(refs, Collections.<String>emptySet()));
    }

    private static void keepIfRecent(List<NoteRef> refs, File trashed, long now) {
        long deletedAt = Trash.deletedAt(trashed.getName());
        if (Trash.isExpired(deletedAt, now)) trashed.delete(); else refs.add(new NoteRef(trashed.getName(), deletedAt));
    }

    private static List<File> files(File dir, List<NoteRef> refs) {
        List<File> files = new ArrayList<>();
        for (NoteRef ref : refs) files.add(new File(dir, ref.name));
        return files;
    }

    private static File[] list(File dir) {
        File[] files = dir.listFiles(TEXT);
        return files == null ? new File[0] : files;
    }

    static void moveToTrash(File note) {
        trashFolder().mkdirs();
        note.renameTo(new File(trashFolder(), Trash.trashedName(note.getName(), System.currentTimeMillis())));
    }

    static void restore(File trashed) {
        trashed.renameTo(new File(folder(), Trash.originalName(trashed.getName())));
    }

    static String read(File file) {
        try (InputStream in = new FileInputStream(file)) {
            return readAll(in);
        } catch (IOException unreadable) {
            return "";
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n = in.read(buffer); n > 0; n = in.read(buffer)) out.write(buffer, 0, n);
        return out.toString("UTF-8");
    }

    static void write(File file, String content) throws IOException {
        folder().mkdirs();
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(content.getBytes("UTF-8"));
        }
    }
}
