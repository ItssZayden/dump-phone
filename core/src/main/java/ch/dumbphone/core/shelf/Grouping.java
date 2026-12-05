package ch.dumbphone.core.shelf;

/** How a shelf is sorted into groups; the reader's choice is kept by name. */
public enum Grouping {
    STATE("État"), AUTHOR("Auteur"), COLLECTION("Collection");

    public final String label;

    Grouping(String label) {
        this.label = label;
    }

    /** By state when nothing, or something unknown, was kept. */
    public static Grouping decode(String kept) {
        for (Grouping g : values()) {
            if (g.name().equals(kept)) return g;
        }
        return STATE;
    }
}
