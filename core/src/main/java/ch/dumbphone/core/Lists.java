package ch.dumbphone.core;

import java.util.ArrayList;
import java.util.List;

/** Copies of a list with one change, leaving the caller's list as it was. */
public final class Lists {
    private Lists() {}

    /** A new list without the item at {@code index}. */
    public static <T> List<T> without(List<T> items, int index) {
        List<T> next = new ArrayList<>(items);
        next.remove(index);
        return next;
    }
}
