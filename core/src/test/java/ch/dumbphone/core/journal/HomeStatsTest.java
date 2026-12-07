package ch.dumbphone.core.journal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ch.dumbphone.core.learn.Grade;
import ch.dumbphone.core.learn.LearnProgress;
import java.util.Collections;
import org.junit.Test;

public class HomeStatsTest {
    private static final long T = 20_000;

    private static LearnProgress read(LearnProgress p, long day, long seconds) {
        return p.read(Collections.singletonMap(day, seconds), 20);
    }

    private static LearnProgress cards(LearnProgress p, long day, int count) {
        LearnProgress next = p;
        for (int i = 0; i < count; i++) next = next.answered(day, Grade.GOOD, 20);
        return next;
    }

    private static HomeStats home(LearnProgress p) {
        return HomeStats.of(p, T, 20, 20);
    }

    @Test public void beforeAnythingTheFlameIsOutAndBothGoalsEmpty() {
        HomeStats home = home(LearnProgress.EMPTY);
        assertFalse(home.lit);
        assertEquals("Pas de série", home.streak);
        assertEquals("0 / 20 min  ·  0 / 20 cartes", home.today);
        assertEquals(0.0, home.goal, 1e-9);
    }

    @Test public void theBarFollowsTheGoalThatIsNearest() {
        assertEquals(0.5, home(read(LearnProgress.EMPTY, T, 600)).goal, 1e-9);
        assertEquals(0.75, home(cards(read(LearnProgress.EMPTY, T, 600), T, 15)).goal, 1e-9);
        assertEquals("10 / 20 min  ·  15 / 20 cartes", home(cards(read(LearnProgress.EMPTY, T, 600), T, 15)).today);
    }

    @Test public void eitherGoalReachedLightsTheFlame() {
        HomeStats byReading = home(read(LearnProgress.EMPTY, T, 1200));
        assertTrue(byReading.lit);
        assertEquals("Objectif atteint", byReading.today);
        assertEquals(1.0, byReading.goal, 1e-9);
        assertEquals("1 jour", byReading.streak);
        assertTrue(home(cards(LearnProgress.EMPTY, T, 20)).lit);
    }

    @Test public void aStreakKeptYesterdayWaitsForTodayWithTheFlameOut() {
        HomeStats home = home(read(read(LearnProgress.EMPTY, T - 1, 1200), T - 2, 1200));
        assertFalse(home.lit);
        assertEquals("2 jours", home.streak);
    }

    @Test public void theSecondLineSaysTheWeekAndTheCardsToReview() {
        LearnProgress friday = cards(LearnProgress.EMPTY, T, 20);
        assertEquals("Semaine : 1 / 5 jours  ·  12 cartes à revoir", HomeStats.more(friday, T, 5, 12));
        assertEquals("Semaine : 1 / 5 jours  ·  1 carte à revoir", HomeStats.more(friday, T, 5, 1));
        assertEquals("Semaine : 0 / 4 jours", HomeStats.more(LearnProgress.EMPTY, T, 4, 0));
    }

    @Test public void eachGoalHasItsOwnLineAndBar() {
        HomeStats home = home(cards(read(LearnProgress.EMPTY, T, 600), T, 5));
        assertEquals("Lecture 10 / 20 min", home.reading);
        assertEquals(0.5, home.readShare, 1e-9);
        assertEquals("Cartes 5 / 20", home.cards);
        assertEquals(0.25, home.cardShare, 1e-9);
    }
}

