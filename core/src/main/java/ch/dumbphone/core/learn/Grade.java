package ch.dumbphone.core.learn;

/** How well a card was known, as the reader says after seeing its answer. */
public enum Grade {
    AGAIN("À revoir", 0), HARD("Difficile", 5), GOOD("Bien", 10), EASY("Facile", 10);

    public final String label;
    /** Points earned by this answer; a forgotten card earns none, so repeating it is not a way to score. */
    public final int points;

    Grade(String label, int points) {
        this.label = label;
        this.points = points;
    }
}
