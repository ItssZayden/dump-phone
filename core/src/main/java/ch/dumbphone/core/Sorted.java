package ch.dumbphone.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** A sorted copy, leaving the caller's list as it was. */
public final class Sorted {
    private Sorted() {}

    public static <T> List<T> copy(List<T> items, Comparator<? super T> order) {
        List<T> sorted = new ArrayList<>(items);
        Collections.sort(sorted, order);
        return sorted;
    }
}
