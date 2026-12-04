package ch.dumbphone.player;

import android.content.Context;
import android.content.SharedPreferences;
import ch.dumbphone.core.player.Audiobook;
import ch.dumbphone.core.player.Listened;
import ch.dumbphone.core.player.Position;
import ch.dumbphone.core.player.Speed;
import ch.dumbphone.core.shelf.Recent;
import java.util.List;

/**
 * What Onde remembers between sessions: where each book stopped, which was played last, which episodes
 * were listened to the end (and when), the playback speed, and whether to delete old listened episodes.
 */
final class Positions {
    private static final String LAST = "last";
    private static final String RECENT = "recent";
    private static final int RECENT_KEPT = 12;
    private static final String SPEED = "speed";
    private static final String AUTO_DELETE = "autoDelete";

    private final SharedPreferences prefs;

    Positions(Context context) {
        prefs = context.getSharedPreferences("positions", Context.MODE_PRIVATE);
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

    Speed speed() {
        return Speed.decode(prefs.getString(SPEED, null));
    }

    void setSpeed(Speed speed) {
        prefs.edit().putString(SPEED, speed.name()).apply();
    }

    boolean autoDelete() {
        return prefs.getBoolean(AUTO_DELETE, false);
    }

    void setAutoDelete(boolean on) {
        prefs.edit().putBoolean(AUTO_DELETE, on).apply();
    }
}
