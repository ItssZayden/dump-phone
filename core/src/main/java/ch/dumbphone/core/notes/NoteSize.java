package ch.dumbphone.core.notes;

import ch.dumbphone.core.Choices;

/** Text size of the notes. */
public enum NoteSize {
    PETITE("Petite", 15), MOYENNE("Moyenne", 18), GRANDE("Grande", 22);

    public final String title;
    public final int sp;

    NoteSize(String title, int sp) {
        this.title = title;
        this.sp = sp;
    }

    public static NoteSize decode(String stored) {
        return Choices.decode(NoteSize.class, stored, MOYENNE);
    }
}
