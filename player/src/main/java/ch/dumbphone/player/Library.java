package ch.dumbphone.player;

import android.os.Environment;
import ch.dumbphone.core.player.Audiobook;
import ch.dumbphone.core.player.Chapter;
import ch.dumbphone.core.player.ChapterFiles;
import ch.dumbphone.core.player.Episode;
import ch.dumbphone.core.player.Episodes;
import ch.dumbphone.core.player.NaturalOrder;
import java.io.File;
import java.io.FileFilter;
import java.io.FilenameFilter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Books are folders under Music/Livres audio, one folder per book; a folder of book folders is a collection. Podcast episodes are the files Onde
 * downloaded under Podcasts/, plus those AntennaPod downloaded before, one folder per show.
 */
final class Library {
    private static final FilenameFilter AUDIO = (dir, name) -> ChapterFiles.isAudio(name);
    private static final FileFilter FOLDERS = File::isDirectory;

    private Library() {}

    static File booksRoot() {
        return new File(Environment.getExternalStorageDirectory(), "Music/Livres audio");
    }

    private static File antennaPodRoot() {
        return new File(Environment.getExternalStorageDirectory(), "Android/data/de.danoeh.antennapod/files/media");
    }

    /** Book folders, in natural order. */
    static List<File> bookFolders() {
        List<File> folders = new ArrayList<>();
        addBooks(folders, booksRoot());
        Collections.sort(folders, (a, b) -> NaturalOrder.INSTANCE.compare(a.getName(), b.getName()));
        return folders;
    }

    /** A folder with audio files is a book; one without is a collection, and its folders are looked at in turn. */
    private static void addBooks(List<File> folders, File parent) {
        for (File f : orEmpty(parent.listFiles(FOLDERS))) {
            if (orEmpty(f.listFiles(AUDIO)).length > 0) folders.add(f); else addBooks(folders, f);
        }
    }

    /** Every downloaded episode, Onde's own and any AntennaPod left, newest first. */
    static List<Episode> episodes(Metadata meta) {
        List<Episode> episodes = new ArrayList<>();
        addShows(episodes, meta, Podcasts.root());
        addShows(episodes, meta, antennaPodRoot());
        return Episodes.newestFirst(episodes);
    }

    private static void addShows(List<Episode> episodes, Metadata meta, File root) {
        for (File show : orEmpty(root.listFiles(FOLDERS))) addEpisodes(episodes, meta, show);
    }

    private static void addEpisodes(List<Episode> episodes, Metadata meta, File show) {
        for (File f : orEmpty(show.listFiles(AUDIO))) episodes.add(episode(meta, f));
    }

    /** A book folder or a single episode file, whichever the path names. */
    static Audiobook open(Metadata meta, String path) {
        File file = new File(path);
        if (file.isDirectory()) return book(meta, file);
        return episode(meta, file).asAudiobook();
    }

    static Audiobook book(Metadata meta, File folder) {
        List<Chapter> chapters = new ArrayList<>();
        for (File f : orEmpty(folder.listFiles(AUDIO))) chapters.add(meta.chapter(f));
        return Audiobook.of(folder.getName(), chapters);
    }

    /** Songs of a music queue, in the order given, with the titles the media index gave them. */
    static List<Chapter> songs(Metadata meta, String[] paths, String[] titles) {
        List<Chapter> songs = new ArrayList<>();
        for (int i = 0; i < paths.length; i++) {
            songs.add(new Chapter(paths[i], titles[i], meta.chapter(new File(paths[i])).durationMs));
        }
        return songs;
    }

    private static Episode episode(Metadata meta, File file) {
        Chapter c = meta.chapter(file);
        return new Episode(file.getParentFile().getName(), file.getPath(), file.getName(), c.title, c.durationMs,
                file.lastModified());
    }

    /** listFiles() answers null for a missing folder. */
    private static File[] orEmpty(File[] files) {
        return files == null ? new File[0] : files;
    }
}
