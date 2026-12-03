package ch.dumbphone.core.notes;

import static org.junit.Assert.assertEquals;

import java.util.TimeZone;
import org.junit.Test;

public class NoteTextTest {
    @Test public void titleIsTheFirstNonBlankLine() {
        assertEquals("Courses", NoteText.title("\n  Courses  \npain\nlait"));
    }

    @Test public void previewIsTheNextNonBlankLine() {
        assertEquals("pain", NoteText.preview("Courses\n\n pain \nlait"));
    }

    @Test public void emptyNoteHasPlaceholderTitleAndNoPreview() {
        assertEquals("Nouvelle note", NoteText.title("  \n "));
        assertEquals("", NoteText.preview("Seulement un titre"));
    }

    @Test public void longTitlesAreCut() {
        String title = NoteText.title("abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyz");
        assertEquals("abcdefghijklmnopqrstuvwxyzabcdefghij…", title);
    }

    @Test public void titleAtTheLimitIsKeptWhole() {
        String exactly36 = "abcdefghijklmnopqrstuvwxyzabcdefghij";
        assertEquals(exactly36, NoteText.title(exactly36));
    }

    @Test public void blankNotesAreNotWorthKeeping() {
        assertEquals(true, NoteText.isBlank(" \n\t"));
        assertEquals(false, NoteText.isBlank("x"));
    }

    @Test public void fileNameComesFromTheLocalTime() {
        TimeZone cet = TimeZone.getTimeZone("Europe/Zurich");
        // 2026-12-02 13:05:09 UTC = 14:05:09 in Zurich
        assertEquals("note-20261202-140509.txt", NoteText.fileName(1_796_216_709_000L, cet));
    }
}
