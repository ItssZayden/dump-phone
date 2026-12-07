package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LevelsLineTest {
    @Test public void pointsAgainstTheNextLevel() {
        assertEquals("0 / 100 pts", Levels.points(0));
        assertEquals("640 / 1000 pts", Levels.points(640));
    }

    @Test public void levelAndFreezes() {
        assertEquals("Niveau 4 · 2 gels", Levels.title(640, 2));
        assertEquals("Niveau 1 · 1 gel", Levels.title(0, 1));
        assertEquals("Niveau 1 · aucun gel", Levels.title(0, 0));
    }

    @Test public void theWeekInShort() {
        assertEquals("Semaine 0 / 5", WeekGoal.chip(LearnProgress.EMPTY, 100, 5));
    }
}
