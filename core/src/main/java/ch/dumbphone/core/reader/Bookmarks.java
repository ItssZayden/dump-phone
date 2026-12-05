package ch.dumbphone.core.reader;

import ch.dumbphone.core.Lists;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A book's bookmarks, in reading order, stored one per line as "position TAB label". */
public final class Bookmarks {
    private Bookmarks() {}

    /** A new list with {@code mark} in its place; a bookmark already at that exact place is replaced. */
    public static List<Bookmark> add(List<Bookmark> marks, Bookmark mark) {
        List<Bookmark> next = new ArrayList<>();
        for (Bookmark m : marks) addIfElsewhere(next, m, mark.at);
        next.add(mark);
        Collections.sort(next, (a, b) -> BookPosition.compare(a.at, b.at));
        return next;
    }

    private static void addIfElsewhere(List<Bookmark> next, Bookmark m, BookPosition at) {
        if (BookPosition.compare(m.at, at) != 0) next.add(m);
    }

    /** Where the bookmark at exactly {@code at} is in the list, or -1. */
    public static int indexAt(List<Bookmark> marks, BookPosition at) {
        for (int i = 0; i < marks.size(); i++) if (BookPosition.compare(marks.get(i).at, at) == 0) return i;
        return -1;
    }

    /** A new list without the bookmark at {@code index}. */
    public static List<Bookmark> remove(List<Bookmark> marks, int index) {
        return Lists.without(marks, index);
    }

    public static String encode(List<Bookmark> marks) {
        StringBuilder out = new StringBuilder();
        for (Bookmark m : marks) out.append(m.at.encode()).append('\t').append(m.label.replaceAll("[\\t\\r\\n]+", " ")).append('\n');
        return out.toString();
    }

    public static List<Bookmark> decode(String stored) {
        List<Bookmark> marks = new ArrayList<>();
        for (String line : (stored == null ? "" : stored).split("\n")) addLine(marks, line.split("\t", 2));
        return marks;
    }

    private static void addLine(List<Bookmark> marks, String[] fields) {
        if (fields.length == 2) marks.add(new Bookmark(BookPosition.decode(fields[0]), fields[1]));
    }
}
