package ch.dumbphone.player;

import android.content.Context;
import android.database.Cursor;
import android.provider.MediaStore;
import ch.dumbphone.core.music.MusicLibrary;
import ch.dumbphone.core.music.Track;
import java.util.ArrayList;
import java.util.List;

/** The songs Android's media index knows, without audiobooks, podcasts or system sounds. */
final class MusicStore {
    private static final String[] COLUMNS = {
        MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.TRACK, MediaStore.Audio.Media.DURATION};

    private MusicStore() {}

    static List<Track> tracks(Context context) {
        Cursor c = context.getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, COLUMNS,
                MediaStore.Audio.Media.IS_MUSIC + " != 0", null, null);
        if (c == null) return new ArrayList<>(); // no SD card mounted
        try {
            return read(c);
        } finally {
            c.close();
        }
    }

    private static List<Track> read(Cursor c) {
        List<Track> tracks = new ArrayList<>();
        while (c.moveToNext()) addIfMusic(tracks, c);
        return tracks;
    }

    private static void addIfMusic(List<Track> tracks, Cursor c) {
        if (!MusicLibrary.isMusic(c.getString(0))) return;
        tracks.add(new Track(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4), c.getLong(5)));
    }
}
