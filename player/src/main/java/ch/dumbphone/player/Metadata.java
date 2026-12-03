package ch.dumbphone.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaMetadataRetriever;
import ch.dumbphone.core.player.Chapter;
import ch.dumbphone.core.player.ChapterFiles;
import java.io.File;
import java.io.IOException;

/**
 * Length and title of audio files. Reading them takes a moment per file, so they are cached; a quick
 * pass answers from the cache alone (unknown files count as empty) so a screen can show at once, and a
 * full pass fills the gaps afterwards.
 */
final class Metadata {
    private final SharedPreferences cache;
    private final boolean cachedOnly;

    private Metadata(Context context, boolean cachedOnly) {
        this.cache = context.getSharedPreferences("chapters", Context.MODE_PRIVATE);
        this.cachedOnly = cachedOnly;
    }

    static Metadata quick(Context context) {
        return new Metadata(context, true);
    }

    static Metadata full(Context context) {
        return new Metadata(context, false);
    }

    Chapter chapter(File f) {
        String key = f.getPath() + "|" + f.length() + "|" + f.lastModified();
        String cached = cache.getString(key, null);
        return ChapterFiles.decode(f.getPath(), cached != null ? cached : missing(key, f));
    }

    private String missing(String key, File f) {
        return cachedOnly ? ChapterFiles.UNREADABLE : readAndKeep(key, f);
    }

    private String readAndKeep(String key, File f) {
        String read = read(f);
        cache.edit().putString(key, read).apply();
        return read;
    }

    private static String read(File f) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(f.getPath());
            return ChapterFiles.encode(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION),
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE));
        } catch (RuntimeException unreadable) {
            // A damaged or misnamed file: list it with no length rather than lose the whole book.
            return ChapterFiles.UNREADABLE;
        } finally {
            release(retriever);
        }
    }

    /** Newer SDKs declare IOException on release(); Android 4.4 never throws it. */
    static void release(MediaMetadataRetriever retriever) {
        try {
            retriever.release();
        } catch (IOException ignored) {
            // nothing left to free
        }
    }
}
