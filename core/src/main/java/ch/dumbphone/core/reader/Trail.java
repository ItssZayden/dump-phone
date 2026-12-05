package ch.dumbphone.core.reader;

import java.util.ArrayDeque;
import java.util.Deque;

/** The places left by a jump (a link, the table of contents, a search, a bookmark): « Retour » goes back to them. */
public final class Trail {
    /** How many places are kept; older ones are forgotten. */
    public static final int MOST = 20;
    private final Deque<BookPosition> left = new ArrayDeque<>();

    /** The reader jumps away from {@code at}. */
    public void leave(BookPosition at) {
        if (isSame(left.peekLast(), at)) return;
        left.addLast(at);
        if (left.size() > MOST) left.removeFirst();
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
