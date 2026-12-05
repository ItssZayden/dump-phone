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
 * Files a shelf so that a book is found without showing them all: in groups by state, author or collection.
 */
public final class Shelving {
    private static final String NO_AUTHOR = "Auteur inconnu";
    private static final String NO_COLLECTION = "Sans collection";
    private static final Comparator<ShelfItem> BY_TITLE =
            (a, b) -> NaturalOrder.INSTANCE.compare(BookSearch.fold(a.title), BookSearch.fold(b.title));

    private Shelving() {}

    private static List<ShelfItem> inOrder(List<ShelfItem> items, Grouping by, List<String> recentKeys) {
        List<ShelfItem> byTitle = Sorted.copy(items, BY_TITLE);
        if (by != Grouping.STATE) return byTitle;
        return Sorted.copy(byTitle, (a, b) -> rank(recentKeys, a) - rank(recentKeys, b));
    }

    /** Where the book is among the recent ones; after them all when it is not. */
    private static int rank(List<String> recentKeys, ShelfItem item) {
        int at = recentKeys.indexOf(item.key);
        return at < 0 ? recentKeys.size() : at;
    }

    /**
     * The books whose title or author holds {@code query}, in the shelf's order; case, accents and the two
     * apostrophes (' and ’) do not count. An empty query finds nothing: the shelf shows its groups instead.
     */
    public static List<ShelfItem> search(List<ShelfItem> items, String query) {
        String wanted = searchable(query.trim());
        List<ShelfItem> found = new ArrayList<>();
        if (wanted.isEmpty()) return found;
        for (ShelfItem item : items) {
            if (searchable(item.title + "\n" + item.author).contains(wanted)) found.add(item);
        }
        return found;
    }

    /** What the search found: "Aucun livre trouvé", "1 livre trouvé", "N livres trouvés". */
    public static String foundLabel(int count) {
        if (count == 0) return "Aucun livre trouvé";
        return count + (count == 1 ? " livre trouvé" : " livres trouvés");
    }

    private static String searchable(String text) {
        return BookSearch.fold(text).replace('’', '\'');
    }

    /**
     * The shelf in groups. By state, each group holds the books opened last first ({@code recentKeys}, the
     * latest first), then the others by title; by author or collection, every group is by title.
     */
    public static List<ShelfGroup> groups(List<ShelfItem> items, Grouping by, List<String> recentKeys) {
        Map<String, List<ShelfItem>> filed = new LinkedHashMap<>();
        Map<String, String> labels = new LinkedHashMap<>();
        for (ShelfItem item : inOrder(items, by, recentKeys)) {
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
        return inside.substring(0, Math.max(0, inside.lastIndexOf('/'))).replace("/", " / ");
    }

    public static String percent(ShelfItem item) {
        return Math.round(item.progress * 100) + " %";
    }
}
