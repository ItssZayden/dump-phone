package ch.dumbphone.core.launcher;

import ch.dumbphone.core.Choices;

/** How large the home screen quote is drawn. */
public enum QuoteSize {
    PETITE("Petite", 22), MOYENNE("Moyenne", 30), GRANDE("Grande", 38);

    public final String title;
    public final int sp;

    QuoteSize(String title, int sp) {
        this.title = title;
        this.sp = sp;
    }

    /** Medium when nothing, or nothing known, is stored. */
    public static QuoteSize decode(String stored) {
        return Choices.decode(QuoteSize.class, stored, MOYENNE);
    }
}
