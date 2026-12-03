package ch.dumbphone.core.notes;

import ch.dumbphone.core.Sorted;
import java.util.List;
import java.util.Set;

/** Pinned notes on top, then the most recently changed first. */
public final class NoteOrder {
    private NoteOrder() {}

    public static List<NoteRef> sort(List<NoteRef> notes, Set<String> pinned) {
        return Sorted.copy(notes, (a, b) -> {
            int byPin = Boolean.compare(pinned.contains(b.name), pinned.contains(a.name));
            return byPin != 0 ? byPin : Long.compare(b.modified, a.modified);
        });
    }
}
