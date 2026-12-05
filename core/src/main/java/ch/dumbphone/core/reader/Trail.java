package ch.dumbphone.core.reader;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The places left by a jump (a link, the table of contents, a search, a bookmark): « Retour » goes back to them; and,
 * as in KOReader, the places « Retour » left, to go forward to again until the next jump.
 */
public final class Trail {
    /** How many places are kept; older ones are forgotten. */
    public static final int MOST = 20;
    private final Deque<BookPosition> left = new ArrayDeque<>();
    private final Deque<BookPosition> ahead = new ArrayDeque<>();

    /** The reader jumps away from {@code at}: the way forward is forgotten. */
    public void leave(BookPosition at) {
        ahead.clear();
        keep(at);
    }

    private void keep(BookPosition at) {
        if (isSame(left.peekLast(), at)) return;
        left.addLast(at);
        if (left.size() > MOST) left.removeFirst();
    }

    /** The place left last, now forgotten, or null; {@code here} is kept to go forward to again. */
    public BookPosition back(BookPosition here) {
        BookPosition to = back();
        if (to != null) ahead.push(here);
        return to;
    }

    /** The place « Retour » left last, or null; {@code here} can be gone back to again. */
    public BookPosition forward(BookPosition here) {
        BookPosition to = ahead.poll();
        if (to != null) keep(here);
        return to;
    }

    public boolean hasAhead() {
        return !ahead.isEmpty();
    }

    /** The place left last, now forgotten; or null when there is none. */
    public BookPosition back() {
        return left.pollLast();
    }

    public boolean isEmpty() {
        return left.isEmpty();
    }

    private static boolean isSame(BookPosition a, BookPosition b) {
        return a != null && BookPosition.compare(a, b) == 0;
    }
}
