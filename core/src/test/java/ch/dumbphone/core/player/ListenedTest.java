package ch.dumbphone.core.player;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import org.junit.Test;

public class ListenedTest {
    private static final long DAY = 86_400_000L;
    private static final long HEARD = 1_796_000_000_000L;

    private static final Audiobook EPISODE = Audiobook.of("Ep", Collections.singletonList(new Chapter("e.mp3", "", 600_000)));

    @Test public void theEndIsTheLastHalfMinute() {
        assertTrue(Listened.isFinished(EPISODE, new Position(0, 570_000)));
        assertFalse(Listened.isFinished(EPISODE, new Position(0, 569_999)));
    }

    @Test public void onlyAFirstEndOfAnEpisodeIsMarked() {
        Position end = new Position(0, 590_000);
        assertTrue(Listened.isNewlyFinished(EPISODE, end, 0));
        assertFalse(Listened.isNewlyFinished(EPISODE, end, 1));
        assertFalse(Listened.isNewlyFinished(EPISODE, new Position(0, 1_000), 0));
        Audiobook songs = Audiobook.music("Titres", "", Collections.singletonList(new Chapter("s.mp3", "", 600_000)));
        assertFalse(Listened.isNewlyFinished(songs, end, 0));
    }

    @Test public void anEpisodeNeverFinishedStays() {
        assertTrue(Listened.shouldDelete(7, 1, 8 * DAY));
        assertFalse(Listened.shouldDelete(7, 0, 8 * DAY));
    }

    @Test public void theMarkShowsOnceHeard() {
        assertEquals("  ·  Écouté", Listened.mark(1));
        assertEquals("", Listened.mark(0));
    }

    @Test public void theChoicesGoFromNeverToAMonth() {
        assertArrayEquals(new int[] {0, 1, 3, 7, 14, 30}, Listened.KEEP_DAYS);
        assertEquals(0, Listened.NEVER);
    }

    @Test public void eachChoiceKeepsItsDays() {
        assertFalse(Listened.shouldDelete(1, HEARD, HEARD + DAY));
        assertTrue(Listened.shouldDelete(1, HEARD, HEARD + DAY + 1));
        assertFalse(Listened.shouldDelete(30, HEARD, HEARD + 30 * DAY));
        assertTrue(Listened.shouldDelete(30, HEARD, HEARD + 30 * DAY + 1));
        assertFalse(Listened.shouldDelete(Listened.NEVER, HEARD, HEARD + 999 * DAY));
    }

    @Test public void theButtonSaysTheChoice() {
        assertEquals("Écoutés effacés : jamais", Listened.keepLabel(0));
        assertEquals("Écoutés effacés : après 1 jour", Listened.keepLabel(1));
        assertEquals("Écoutés effacés : après 14 jours", Listened.keepLabel(14));
    }

    @Test public void theDialogListsTheChoices() {
        assertArrayEquals(new String[] {"Jamais", "Après 1 jour", "Après 3 jours", "Après 7 jours", "Après 14 jours",
                "Après 30 jours"}, Listened.keepChoices());
    }

    @Test public void theOldSwitchGivesSevenDaysOrNever() {
        assertEquals(7, Listened.keepDays(-1, true));
        assertEquals(Listened.NEVER, Listened.keepDays(-1, false));
        assertEquals(14, Listened.keepDays(14, false));
        assertEquals(Listened.NEVER, Listened.keepDays(0, true));
    }

    @Test public void aDayCountNotOfferedIsSevenDays() {
        assertEquals(7, Listened.keepDays(5, false));
        assertEquals(7, Listened.keepDays(-2, false));
    }
}
