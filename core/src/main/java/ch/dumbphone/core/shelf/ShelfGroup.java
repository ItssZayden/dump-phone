package ch.dumbphone.core.shelf;

import java.util.Collections;
import java.util.List;

/** A group of a shelf, shown folded as one line: an author, a collection or a state, with its books. */
public final class ShelfGroup {
    public final String label;
    public final List<ShelfItem> items;

    ShelfGroup(String label, List<ShelfItem> items) {
        this.label = label;
        this.items = Collections.unmodifiableList(items);
    }

    /** The folded line: the label and how many books it holds. */
    public String header() {
        return label + "  ·  " + items.size();
    }
}
