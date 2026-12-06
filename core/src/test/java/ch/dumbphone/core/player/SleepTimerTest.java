package ch.dumbphone.core.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SleepTimerTest {
    private static final long NOW = 1_000_000;

    @Test public void theChoicesAreOffMinutesAndTheEndOfTheChapter() {
        assertEquals("Désactivé", SleepTimer.LABELS[0]);
        assertEquals("Fin du chapitre", SleepTimer.LABELS[SleepTimer.LABELS.length - 1]);
        assertEquals(6, SleepTimer.LABELS.length);
        assertSame(SleepTimer.OFF, SleepTimer.chosen(0, NOW));
        assertFalse(SleepTimer.OFF.isOn());
    }

    @Test public void minutesEndAtTheirTime() {
        SleepTimer quarter = SleepTimer.chosen(1, NOW);
        assertTrue(quarter.isOn());
        assertFalse(quarter.atChapterEnd);
        assertEquals(15 * 60_000, quarter.remaining(NOW));
        assertFalse(quarter.due(NOW + 15 * 60_000 - 1));
        assertTrue(quarter.due(NOW + 15 * 60_000));
        assertEquals(0, quarter.remaining(NOW + 20 * 60_000));
        assertEquals(60 * 60_000, SleepTimer.chosen(4, NOW).remaining(NOW));
    }

    @Test public void theEndOfTheChapterHasNoTime() {
        SleepTimer chapter = SleepTimer.chosen(5, NOW);
        assertTrue(chapter.isOn());
        assertTrue(chapter.atChapterEnd);
        assertEquals(0, chapter.remaining(NOW));
        assertFalse(chapter.due(NOW + 99 * 60_000));
        assertEquals(1f, chapter.volume(NOW + 99 * 60_000), 0);
        assertFalse(SleepTimer.OFF.atChapterEnd);
        assertFalse(SleepTimer.OFF.due(NOW));
    }

    @Test public void theSoundFadesOutOverTheLastThirtySeconds() {
        SleepTimer quarter = SleepTimer.chosen(1, NOW);
        long end = NOW + 15 * 60_000;
        assertEquals(1f, quarter.volume(NOW), 0);
        assertEquals(1f, quarter.volume(end - 30_000), 0);
        assertEquals(0.5f, quarter.volume(end - 15_000), 0.001);
        assertEquals(0f, quarter.volume(end), 0);
        assertEquals(0f, quarter.volume(end + 5_000), 0);
        assertEquals(1f, SleepTimer.OFF.volume(NOW), 0);
    }

    @Test public void theButtonSaysWhatWillHappen() {
        assertEquals("Minuteur", SleepTimer.OFF.label(NOW));
        assertEquals("Fin du chapitre", SleepTimer.chosen(5, NOW).label(NOW));
        assertEquals("Arrêt dans 15 min", SleepTimer.chosen(1, NOW).label(NOW));
        assertEquals("Arrêt dans 1 min", SleepTimer.chosen(1, NOW).label(NOW + 15 * 60_000 - 1_000));
    }

    @Test public void offHasNoTimeLeft() {
        assertEquals(0, SleepTimer.OFF.remaining(NOW));
    }
}
