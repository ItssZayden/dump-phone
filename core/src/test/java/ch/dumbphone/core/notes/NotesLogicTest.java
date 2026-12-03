package ch.dumbphone.core.notes;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

public class NotesLogicTest {
    private static final long DAY = 86_400_000L;

    // --- search

    @Test public void searchIgnoresCaseAndAccents() {
        assertTrue(NoteSearch.matches("Idées pour Noël", "idees"));
        assertTrue(NoteSearch.matches("Idées pour Noël", "NOEL"));
    }

    @Test public void searchMissesWhatIsNotThere() {
        assertFalse(NoteSearch.matches("Courses", "pain"));
    }

    @Test public void emptySearchShowsEverything() {
        assertTrue(NoteSearch.matches("Courses", "  "));
    }

    // --- order

    @Test public void pinnedNotesComeFirstThenNewest() {
        NoteRef old = new NoteRef("a.txt", 1), recent = new NoteRef("b.txt", 9), pinned = new NoteRef("c.txt", 5);
        List<NoteRef> sorted = NoteOrder.sort(Arrays.asList(old, recent, pinned), new HashSet<>(Collections.singletonList("c.txt")));
        assertEquals(Arrays.asList(pinned, recent, old), sorted);
    }

    @Test public void severalPinnedNotesAreNewestFirst() {
        NoteRef a = new NoteRef("a.txt", 1), b = new NoteRef("b.txt", 2);
        assertEquals(Arrays.asList(b, a), NoteOrder.sort(Arrays.asList(a, b), new HashSet<>(Arrays.asList("a.txt", "b.txt"))));
    }

    // --- checklists

    @Test public void checklistLinesAreRecognised() {
        List<Checklist.Line> lines = Checklist.lines("Courses\n- [ ] pain\n- [x] lait\n- [X] oeufs\n-[ ] pas une case");
        assertEquals(Checklist.Kind.TEXT, lines.get(0).kind);
        assertEquals(Checklist.Kind.OPEN, lines.get(1).kind);
        assertEquals("pain", lines.get(1).text);
        assertEquals(Checklist.Kind.DONE, lines.get(2).kind);
        assertEquals(Checklist.Kind.DONE, lines.get(3).kind);
        assertEquals(Checklist.Kind.TEXT, lines.get(4).kind);
    }

    @Test public void togglingChecksAndUnchecksOneLine() {
        String note = "Courses\n- [ ] pain\n- [x] lait";
        assertEquals("Courses\n- [x] pain\n- [x] lait", Checklist.toggle(note, 1));
        assertEquals("Courses\n- [ ] pain\n- [ ] lait", Checklist.toggle(note, 2));
    }

    @Test public void togglingPlainTextChangesNothing() {
        assertEquals("Courses\n- [ ] pain", Checklist.toggle("Courses\n- [ ] pain", 0));
    }

    @Test public void progressCountsDoneAmongBoxes() {
        assertArrayEquals(new int[] {1, 3}, Checklist.progress("x\n- [ ] a\n- [x] b\n- [ ] c"));
        assertArrayEquals(new int[] {0, 0}, Checklist.progress("pas de cases"));
    }

    @Test public void aNewBoxStartsTheLine() {
        assertEquals("- [ ] ", Checklist.NEW_BOX);
    }

    @Test public void aBoxIsInsertedAtTheStartOfTheCursorsLine() {
        assertEquals("Courses\n- [ ] pain", Checklist.insertBox("Courses\npain", 10));
        assertEquals("- [ ] Courses", Checklist.insertBox("Courses", 0));
        assertEquals("a\n- [ ] ", Checklist.insertBox("a\n", 2));
    }

    @Test public void aLineThatIsAlreadyABoxKeepsOneBox() {
        assertEquals("- [ ] pain", Checklist.insertBox("- [ ] pain", 8));
    }

    // --- trash

    @Test public void trashKeepsNotesThirtyDays() {
        assertFalse(Trash.isExpired(0, 30 * DAY));
        assertTrue(Trash.isExpired(0, 30 * DAY + 1));
    }

    @Test public void trashSaysHowLongIsLeft() {
        assertEquals("Supprimée dans 30 jours", Trash.left(0, 0));
        assertEquals("Supprimée dans 1 jour", Trash.left(0, 29 * DAY + 1));
        assertEquals("Supprimée aujourd'hui", Trash.left(0, 30 * DAY));
    }

    @Test public void theTrashedNameRemembersWhenAndWhat() {
        String trashed = Trash.trashedName("note-1.txt", 1_234L);
        assertEquals("1234__note-1.txt", trashed);
        assertEquals("note-1.txt", Trash.originalName(trashed));
        assertEquals(1_234L, Trash.deletedAt(trashed));
    }

    @Test public void aTrashFileWithoutDateCountsAsJustDeleted() {
        assertEquals("vieux.txt", Trash.originalName("vieux.txt"));
        assertEquals(Long.MAX_VALUE, Trash.deletedAt("vieux.txt"));
        assertEquals(Long.MAX_VALUE, Trash.deletedAt("abc__vieux.txt"));
    }

    // --- style choices

    @Test public void noteSizesGrowAndDefaultToMedium() {
        assertTrue(NoteSize.PETITE.sp < NoteSize.MOYENNE.sp);
        assertTrue(NoteSize.MOYENNE.sp < NoteSize.GRANDE.sp);
        assertEquals(NoteSize.MOYENNE, NoteSize.decode(null));
        assertEquals(NoteSize.GRANDE, NoteSize.decode("GRANDE"));
    }

    @Test public void noteFontDefaultsToInter() {
        assertEquals(NoteFont.INTER, NoteFont.decode("?"));
        assertEquals(NoteFont.MONO, NoteFont.decode("MONO"));
    }

    @Test public void aFinalEmptyLineIsKept() {
        assertEquals(2, Checklist.lines("a\n").size());
        assertEquals("- [x] a\n", Checklist.toggle("- [ ] a\n", 0));
    }

    @Test public void theBoxGoesOnTheLineTheCursorEnds() {
        assertEquals("- [ ] a\nb", Checklist.insertBox("a\nb", 1));
    }

    @Test public void trashDatesWorkWithRealClocks() {
        long trashed = 1_796_000_000_000L;
        assertFalse(Trash.isExpired(trashed, trashed + DAY));
        assertEquals("Supprimée dans 29 jours", Trash.left(trashed, trashed + DAY));
    }

    @Test public void oddTrashNamesAreReadSafely() {
        assertEquals("note.txt", Trash.originalName("__note.txt"));
        assertEquals(Long.MAX_VALUE, Trash.deletedAt("5.txt"));
    }
}
