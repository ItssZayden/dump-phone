package ch.dumbphone.core.shelf;

/** How far a book is: the groups of the shelf sorted by state, in this order. */
public enum ShelfState {
    READING("En cours"), NOT_STARTED("Pas commencés"), FINISHED("Terminés");

    /** The last pages of a book are often notes or credits: nearly all of it read counts as finished. */
    private static final double NEARLY_ALL = 0.98;

    public final String label;

    ShelfState(String label) {
        this.label = label;
    }

    public static ShelfState of(double progress) {
        if (progress <= 0) return NOT_STARTED;
        return progress >= NEARLY_ALL ? FINISHED : READING;
    }
}
