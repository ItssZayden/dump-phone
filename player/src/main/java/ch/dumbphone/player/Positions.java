package ch.dumbphone.player;

import android.content.Context;
import android.content.SharedPreferences;
import ch.dumbphone.core.player.Audiobook;
import ch.dumbphone.core.player.Listened;
import ch.dumbphone.core.player.Position;
import ch.dumbphone.core.player.Speed;
import ch.dumbphone.core.shelf.Recent;
import ch.dumbphone.ui.PrefsCopy;
import java.util.List;

/**
 * What Onde remembers between sessions: where each book stopped, which was played last, which episodes
 * were listened to the end (and when), the playback speed of each book or show, and whether to delete old listened
 * episodes.
 */
final class Positions {
    private static final String LAST = "last";
    private static final String RECENT = "recent";
    private static final int RECENT_KEPT = 12;
    private static final String SPEED = "speed";
    private static final String AUTO_DELETE = "autoDelete";
    private static final String KEEP_DAYS = "keepDays";
    private static final String AUTO_DOWNLOAD = "autoDownload";

    private final SharedPreferences prefs;

    Positions(Context context) {
        prefs = context.getSharedPreferences("positions", Context.MODE_PRIVATE);
        PrefsCopy.attach(prefs, "onde");
    }

    Position of(Audiobook book) {
        return book.restore(prefs.getString("pos:" + book.title, null));
    }

    /** Saves the position, and the moment a book or episode is first heard to its end. */
    void save(Audiobook book, Position position) {
        SharedPreferences.Editor edit = prefs.edit().putString("pos:" + book.title, position.encode())
                .putString(LAST, book.title)
                .putString(RECENT, Recent.encode(Recent.push(recent(), book.title, RECENT_KEPT)));
        if (Listened.isNewlyFinished(book, position, finishedAt(book.title))) {
            edit.putLong("done:" + book.title, System.currentTimeMillis());
        }
        edit.apply();
    }

    /** When the book or episode keyed {@code title} was heard to its end; 0 if not yet. */
    long finishedAt(String title) {
        return prefs.getLong("done:" + title, 0);
    }

    /** What was played last (books, episodes, music), the latest first. */
    List<String> recent() {
        return Recent.decode(prefs.getString(RECENT, prefs.getString(LAST, "")));
    }

    /** Folder of the book played last, or null. */
    String last() {
        return prefs.getString(LAST, null);
    }

    /** The book's or show's own speed; until it has one, the speed chosen last. */
    Speed speed(Audiobook book) {
        return Speed.decode(prefs.getString(SPEED + ":" + book.speedKey(), prefs.getString(SPEED, null)));
    }

    void setSpeed(Audiobook book, Speed speed) {
        prefs.edit().putString(SPEED + ":" + book.speedKey(), speed.name()).putString(SPEED, speed.name()).apply();
    }

    /** Days a listened episode stays; until chosen, the old on/off switch decides. */
    int keepDays() {
        return Listened.keepDays(prefs.getInt(KEEP_DAYS, -1), prefs.getBoolean(AUTO_DELETE, false));
    }

    void setKeepDays(int days) {
        prefs.edit().putInt(KEEP_DAYS, days).apply();
    }

    /** New episodes downloaded at night; on until turned off. */
    boolean autoDownload() {
        return prefs.getBoolean(AUTO_DOWNLOAD, true);
    }

    void setAutoDownload(boolean on) {
        prefs.edit().putBoolean(AUTO_DOWNLOAD, on).apply();
    }
}
