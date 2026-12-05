package ch.dumbphone.player;

import android.app.Activity;
import android.content.Intent;
import android.widget.LinearLayout;
import ch.dumbphone.core.Durations;
import ch.dumbphone.core.player.Audiobook;
import ch.dumbphone.core.player.Position;
import ch.dumbphone.core.shelf.ShelfItem;
import ch.dumbphone.core.shelf.Shelving;
import ch.dumbphone.ui.ShelfView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The audiobooks as a filed shelf: those being heard on top, the rest in folded groups. */
final class AudioShelf implements ShelfView.Host {
    private final Activity activity;
    private final Positions positions;
    private final Map<String, Audiobook> books = new HashMap<>();
    private final Map<String, String> paths = new HashMap<>();

    /** {@code folders}: each book with the path of its folder. */
    AudioShelf(Activity activity, Positions positions, Map<Audiobook, String> folders) {
        this.activity = activity;
        this.positions = positions;
        for (Map.Entry<Audiobook, String> entry : folders.entrySet()) {
            books.put(entry.getKey().title, entry.getKey());
            paths.put(entry.getKey().title, entry.getValue());
        }
    }

    void show(LinearLayout content) {
        new ShelfView(activity, content, "audiobooks", this).show(items(), positions.recent());
    }

    private List<ShelfItem> items() {
        List<ShelfItem> items = new ArrayList<>();
        for (Audiobook book : books.values()) items.add(item(book));
        return items;
    }

    private ShelfItem item(Audiobook book) {
        return new ShelfItem(book.title, book.name, book.author,
                Shelving.collection(Library.booksRoot().getPath(), paths.get(book.title)), heard(book));
    }

    /** A book heard to its end once stays finished, even when it is started again. */
    private double heard(Audiobook book) {
        return positions.finishedAt(book.title) > 0 ? 1 : book.progress(positions.of(book));
    }

    @Override public void open(ShelfItem item) {
        activity.startActivity(new Intent(activity, PlayerActivity.class)
                .putExtra(PlayerActivity.EXTRA_PATH, paths.get(item.key)));
    }

    @Override public String note(ShelfItem item) {
        Audiobook book = books.get(item.key);
        Position at = positions.of(book);
        return book.chapters().size() + " chapitres  ·  " + Durations.human(book.remainingMs(at) / 1000) + " restantes";
    }
}
