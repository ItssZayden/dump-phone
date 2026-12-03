package ch.dumbphone.core.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The library split into the book being listened to and all the others. */
public final class Bookshelf {
    /** The book played last, or null. */
    public final Audiobook current;
    public final List<Audiobook> others;

    private Bookshelf(Audiobook current, List<Audiobook> others) {
        this.current = current;
        this.others = Collections.unmodifiableList(others);
    }

    public static Bookshelf of(List<Audiobook> books, String lastTitle) {
        Audiobook current = null;
        List<Audiobook> others = new ArrayList<>();
        for (Audiobook book : books) {
            if (book.title.equals(lastTitle)) current = book; else others.add(book);
        }
        return new Bookshelf(current, others);
    }
}
