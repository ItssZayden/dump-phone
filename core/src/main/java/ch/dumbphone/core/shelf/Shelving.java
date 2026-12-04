package ch.dumbphone.core.shelf;

import ch.dumbphone.core.Sorted;
import ch.dumbphone.core.player.NaturalOrder;
import ch.dumbphone.core.reader.BookSearch;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Files a shelf so that a book is found without showing them all: the few being read on top, the rest in
 * groups by state, author or collection.
 */
public final class Shelving {
    private static final String NO_AUTHOR = "Auteur inconnu";
    private static final String NO_COLLECTION = "Sans collection";
    private static final Comparator<ShelfItem> BY_TITLE =
            (a, b) -> NaturalOrder.INSTANCE.compare(BookSearch.fold(a.title), BookSearch.fold(b.title));

    private Shelving() {}

    /** The books being read, those opened last first (then by title), {@code max} at most. */
    public static List<ShelfItem> current(List<ShelfItem> items, List<String> recentKeys, int max) {
        List<ShelfItem> reading = new ArrayList<>();
        for (ShelfItem item : Sorted.copy(items, BY_TITLE)) addIf(reading, item, ShelfState.of(item.progress) == ShelfState.READING);
        List<ShelfItem> latestFirst = Sorted.copy(reading, (a, b) -> rank(recentKeys, a) - rank(recentKeys, b));
        return new ArrayList<>(latestFirst.subList(0, Math.min(max, latestFirst.size())));
    }

    /** Where the book is among the recent ones; after them all when it is not. */
    private static int rank(List<String> recentKeys, ShelfItem item) {
        int at = recentKeys.indexOf(item.key);
        return at < 0 ? recentKeys.size() : at;
    }

    private static void addIf(List<ShelfItem> list, ShelfItem item, boolean wanted) {
        if (wanted) list.add(item);
    }

    /**
     * The shelf in groups, each sorted by title. By state, the books already shown on {@code top} are not
     * listed again; by author or collection every book is there, so a group is whole.
     */
    public static List<ShelfGroup> groups(List<ShelfItem> items, Grouping by, List<ShelfItem> top) {
        Map<String, List<ShelfItem>> filed = new LinkedHashMap<>();
        Map<String, String> labels = new LinkedHashMap<>();
        for (ShelfItem item : Sorted.copy(items, BY_TITLE)) {
            if (by == Grouping.STATE && top.contains(item)) continue;
            String label = label(item, by);
            String sortKey = sortKey(item, by, label);
            if (!filed.containsKey(sortKey)) filed.put(sortKey, new ArrayList<ShelfItem>());
            if (!labels.containsKey(sortKey)) labels.put(sortKey, label);
            filed.get(sortKey).add(item);
        }
        List<ShelfGroup> groups = new ArrayList<>();
        for (String sortKey : Sorted.copy(new ArrayList<>(filed.keySet()), NaturalOrder.INSTANCE)) {
            groups.add(new ShelfGroup(labels.get(sortKey), filed.get(sortKey)));
        }
        return groups;
    }

    private static String label(ShelfItem item, Grouping by) {
        switch (by) {
            case AUTHOR: return orElse(item.author, NO_AUTHOR);
            case COLLECTION: return orElse(item.collection, NO_COLLECTION);
            default: return ShelfState.of(item.progress).label;
        }
    }

    private static String orElse(String text, String whenEmpty) {
        return text.trim().isEmpty() ? whenEmpty : text.trim();
    }

    /**
     * What orders the groups: the states in their own order; names without accents or capitals, the group of
     * books without one last.
     */
    private static String sortKey(ShelfItem item, Grouping by, String label) {
        if (by == Grouping.STATE) return String.valueOf(ShelfState.of(item.progress).ordinal());
        boolean unnamed = label.equals(NO_AUTHOR) || label.equals(NO_COLLECTION);
        return (unnamed ? "1" : "0") + BookSearch.fold(label);
    }

    /** The folders between the shelf's root and the book, as its collection; "" for a book at the root. */
    public static String collection(String rootPath, String bookPath) {
        String inside = bookPath.substring(rootPath.length() + 1);
        int lastSlash = inside.lastIndexOf('/');
        return lastSlash < 0 ? "" : inside.substring(0, lastSlash).replace("/", " / ");
    }

    public static String percent(ShelfItem item) {
        return Math.round(item.progress * 100) + " %";
    }

    /**
     * Under a book's title in a short line: its author (not under a group that already names it), how far
     * it is, and the owner's note, those there are.
     */
    public static String rowNote(ShelfItem item, String note, Grouping by) {
        StringBuilder line = new StringBuilder();
        String author = by == Grouping.AUTHOR ? "" : item.author.trim();
        for (String part : new String[] {author, percent(item), note}) {
            if (!part.isEmpty()) line.append(line.length() > 0 ? "  ·  " : "").append(part);
        }
        return line.toString();
    }
}
