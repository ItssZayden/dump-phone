package ch.dumbphone.launcher;

import android.os.Environment;
import ch.dumbphone.core.Days;
import ch.dumbphone.core.backup.Backup;
import ch.dumbphone.ui.PrefsCopy;
import ch.dumbphone.ui.Streams;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * The backups of the apps' data, as zip archives in Sauvegardes/ on the SD card (see {@link Backup}). Each work
 * here is slow: it runs off the main thread and answers with the sentence to show.
 */
final class Backups {
    private Backups() {}

    private static File sd() {
        return Environment.getExternalStorageDirectory();
    }

    private static File folder() {
        return new File(sd(), Backup.FOLDER);
    }

    /** The archives there are, the newest first. */
    static List<String> archives() {
        String[] names = folder().list();
        return Backup.archives(names == null ? Collections.<String>emptyList() : Arrays.asList(names));
    }

    /**
     * A new archive; then only the {@value Backup#KEEP} newest stay. Each work is synchronized: the daily backup and
     * a tap never write at the same time.
     */
    static synchronized String saveNow() {
        try {
            return Backup.saved(saveAndTrim());
        } catch (IOException e) {
            return cannotSave(e);
        }
    }

    private static int saveAndTrim() throws IOException {
        int files = save();
        trim();
        return files;
    }

    private static String cannotSave(IOException e) {
        return "Sauvegarde impossible : " + e.getMessage();
    }

    /**
     * The data as it is now goes into a new archive first: a restore can be undone. The old archives go only once
     * the files are back, as the one put back may be the oldest.
     */
    static synchronized String restore(String archive) {
        try {
            save();
            int files = putBack(new File(folder(), archive));
            trim();
            return Backup.restored(files);
        } catch (IOException e) {
            return "Restauration impossible : " + e.getMessage();
        }
    }

    /** The first backup of the day, if none was made yet. Quiet: null, unless it failed. */
    static synchronized String saveIfDue() {
        if (!Backup.isDue(archives(), today())) return null;
        try {
            saveAndTrim();
            return null;
        } catch (IOException e) {
            return cannotSave(e);
        }
    }

    private static String today() {
        long now = System.currentTimeMillis();
        return Days.date(Days.localDay(now / 1000, TimeZone.getDefault().getOffset(now) / 1000));
    }

    private static void trim() {
        for (String old : Backup.extra(archives())) new File(folder(), old).delete();
    }

    /**
     * Written beside, then renamed: an archive cut short never looks whole, and one already there is never
     * replaced. Returns the count of files.
     */
    private static int save() throws IOException {
        List<String> paths = paths();
        File archive = newArchive();
        File next = new File(archive.getPath() + ".nouveau");
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(next))) {
            for (String path : paths) add(zip, path);
        }
        if (!next.renameTo(archive)) throw new IOException("l'archive n'a pas pu être nommée");
        return paths.size();
    }

    /** The archive of this second, in a folder there is; never one already made. */
    private static File newArchive() throws IOException {
        File archive = new File(folder(), name(Calendar.getInstance()));
        if (archive.exists()) throw new IOException("une sauvegarde de cette seconde existe déjà");
        folder().mkdirs();
        return archive;
    }

    private static String name(Calendar now) {
        return Backup.name(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH),
                now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), now.get(Calendar.SECOND));
    }

    private static List<String> paths() {
        List<String> paths = new ArrayList<>();
        for (String folder : Backup.FOLDERS) walk(new File(sd(), folder), folder, paths);
        for (String file : Backup.FILES) visit(new File(sd(), file), file, paths);
        return paths;
    }

    private static void walk(File folder, String path, List<String> into) {
        File[] children = folder.listFiles();
        if (children == null) return;
        for (File child : children) visit(child, path + "/" + child.getName(), into);
    }

    private static void visit(File file, String path, List<String> into) {
        if (file.isDirectory()) walk(file, path, into);
        else if (isKept(file, path)) into.add(path);
    }

    /** A file there is (a single file kept may be missing), of the apps' data. */
    private static boolean isKept(File file, String path) {
        return file.isFile() && Backup.kept(path);
    }

    private static void add(ZipOutputStream zip, String path) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        try (InputStream in = new FileInputStream(new File(sd(), path))) {
            Streams.copy(in, zip);
        }
        zip.closeEntry();
    }

    /** Each file of the archive goes back to its place; the apps take their settings again. */
    private static int putBack(File archive) throws IOException {
        int files = 0;
        try (ZipInputStream zip = new ZipInputStream(new FileInputStream(archive))) {
            for (ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) files += putBack(zip, e);
        }
        return files;
    }

    /** 1 for a file put back; 0 for a folder, or a path outside the apps' data, which is left out. */
    private static int putBack(ZipInputStream zip, ZipEntry entry) throws IOException {
        if (entry.isDirectory() || !Backup.kept(entry.getName())) return 0;
        write(new File(sd(), entry.getName()), zip);
        askBack(Backup.settingsCopy(entry.getName()));
        return 1;
    }

    private static void write(File file, InputStream in) throws IOException {
        File next = new File(file.getPath() + ".nouveau");
        file.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(next)) {
            Streams.copy(in, out);
        }
        if (!next.renameTo(file)) throw new IOException(file.getName() + " n'a pas pu être remis");
    }

    private static void askBack(String app) {
        if (app != null) PrefsCopy.askBack(app);
    }
}
