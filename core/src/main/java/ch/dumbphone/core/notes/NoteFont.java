package ch.dumbphone.core.notes;

import ch.dumbphone.core.Choices;

/** Font of the notes: the apps' Inter, or a fixed-width font for lists and code. */
public enum NoteFont {
    INTER("Inter"), MONO("Machine à écrire");

    public final String title;

    NoteFont(String title) {
        this.title = title;
    }

    public static NoteFont decode(String stored) {
        return Choices.decode(NoteFont.class, stored, INTER);
    }
}
