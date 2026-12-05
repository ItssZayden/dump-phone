package ch.dumbphone.core.reader;

/**
 * Words the reader marked in a chapter, with an optional note. The words are found again by their text:
 * {@code nth} says which of the chapter's identical passages it is, counting from 0. {@code fraction} is
 * roughly how far into the chapter they are (0 to 1), for the order of the list.
 */
public final class Highlight {
    public final int chapter;
    public final double fraction;
    public final String text;
    public final int nth;
    public final String note;

    public Highlight(int chapter, double fraction, String text, int nth, String note) {
        this.chapter = chapter;
        this.fraction = fraction;
        this.text = text;
        this.nth = nth;
        this.note = note;
    }

    public BookPosition at() {
        return new BookPosition(chapter, fraction);
    }

    /** The same words, in the same place, as {@code other}. */
    boolean samePassage(Highlight other) {
        return chapter == other.chapter && nth == other.nth && text.equals(other.text);
    }

    public Highlight withNote(String newNote) {
        return new Highlight(chapter, fraction, text, nth, newNote);
    }
}
