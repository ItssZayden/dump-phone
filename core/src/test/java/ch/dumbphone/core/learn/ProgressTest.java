package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import org.junit.Test;

public class ProgressTest {
    private static final long T = 20_000;
    private static final int GOAL = 2;

    private static LearnProgress good(LearnProgress progress, long day, int times) {
        LearnProgress next = progress;
        for (int i = 0; i < times; i++) next = next.answered(day, Grade.GOOD, GOAL);
        return next;
    }

    private static Map<Long, Long> seconds(long day, long seconds) {
        return Collections.singletonMap(day, seconds);
    }

    // --- points and the day's count

    @Test public void aKnownCardEarnsPointsAndCountsForTheDay() {
        LearnProgress p = LearnProgress.EMPTY.answered(T, Grade.GOOD, GOAL).answered(T, Grade.HARD, GOAL);
        assertEquals(15, p.points);
        assertEquals(2, p.cards(T));
        assertEquals(0, p.cards(T - 1));
    }

    @Test public void aForgottenCardEarnsNothingAndDoesNotCount() {
        LearnProgress p = LearnProgress.EMPTY.answered(T, Grade.AGAIN, GOAL);
        assertEquals(0, p.points);
        assertEquals(0, p.cards(T));
    }

    // --- the goal and the streak

    @Test public void theFlameBurnsOnceTheDaysGoalIsReached() {
        assertFalse(good(LearnProgress.EMPTY, T, 1).lit(T));
        assertTrue(good(LearnProgress.EMPTY, T, 2).lit(T));
        assertEquals(1, good(LearnProgress.EMPTY, T, 2).streak(T));
        assertEquals(0, good(LearnProgress.EMPTY, T, 1).streak(T));
    }

    @Test public void aGoalLoweredUnderTheDaysCardsReachesTheDayAtOnce() {
        LearnProgress p = LearnProgress.EMPTY;
        for (int i = 0; i < 17; i++) p = p.answered(T, Grade.GOOD, 20);
        assertFalse(p.lit(T));
        assertTrue(p.goalChanged(T, 10).lit(T));
        assertEquals(1, p.goalChanged(T, 10).streak(T));
        assertFalse(p.goalChanged(T, 20).lit(T));
        assertTrue(p.goalChanged(T, 17).lit(T));
    }

    @Test public void aDayStaysReachedWhenTheGoalIsRaisedLater() {
        LearnProgress p = good(LearnProgress.EMPTY, T, 2).answered(T, Grade.GOOD, 50);
        assertTrue(p.lit(T));
    }

    @Test public void theStreakCountsDaysInARowUpToTodayOrYesterday() {
        LearnProgress p = good(good(good(LearnProgress.EMPTY, T - 2, 2), T - 1, 2), T, 2);
        assertEquals(3, p.streak(T));
        assertEquals(3, p.streak(T + 1));
        assertFalse(p.lit(T + 1));
        assertEquals(0, p.streak(T + 2));
    }

    @Test public void theGoalIsSaidInCards() {
        assertEquals("1 / 2 cartes", good(LearnProgress.EMPTY, T, 1).goalLabel(T, GOAL));
        assertEquals("Objectif atteint", good(LearnProgress.EMPTY, T, 2).goalLabel(T, GOAL));
        assertEquals(0.5, good(LearnProgress.EMPTY, T, 1).goalShare(T, GOAL), 1e-9);
        assertEquals(1.0, good(LearnProgress.EMPTY, T, 5).goalShare(T, GOAL), 1e-9);
    }

    // --- streak freezes

    @Test public void aFreezeIsEarnedEveryFiveHundredPointsTwoAtMost() {
        assertEquals(0, good(LearnProgress.EMPTY, T, 49).freezes);
        assertEquals(1, good(LearnProgress.EMPTY, T, 50).freezes);
        assertEquals(2, good(LearnProgress.EMPTY, T, 100).freezes);
        assertEquals(2, good(LearnProgress.EMPTY, T, 150).freezes);
    }

    @Test public void aFreezeSavesTheStreakOverAMissedDay() {
        LearnProgress p = good(good(LearnProgress.EMPTY, T - 3, 50), T - 2, 2);
        assertEquals(1, p.freezes);
        LearnProgress settled = p.settled(T);
        assertEquals(0, settled.freezes);
        assertEquals(2, settled.streak(T));
        assertEquals(3, good(settled, T, 2).streak(T));
        assertEquals(0, p.streak(T));
    }

    @Test public void freezesAreNotSpentWhenTheyCannotSaveTheStreak() {
        LearnProgress oneFreeze = good(good(LearnProgress.EMPTY, T - 4, 50), T - 3, 2);
        assertEquals(1, oneFreeze.settled(T).freezes);
        assertEquals(0, oneFreeze.settled(T).streak(T));
        assertEquals(1, good(LearnProgress.EMPTY, T, 50).settled(T + 10).freezes);
    }

    @Test public void nothingIsSpentWhenNoDayWasMissed() {
        LearnProgress p = good(good(LearnProgress.EMPTY, T - 1, 50), T, 2);
        assertEquals(1, p.settled(T).freezes);
        assertEquals(1, p.settled(T + 1).freezes);
        assertEquals(1, LearnProgress.EMPTY.settled(T).freezes + 1);
    }

    @Test public void aFreezeCoversEachMissedDayButNotTheLastDayReachedNorToday() {
        LearnProgress p = good(LearnProgress.EMPTY, T - 3, 100).settled(T);
        assertEquals("points\t1000\ngels\t0\njour\t" + (T - 3) + "\t100\t1\ngel\t" + (T - 2) + "\ngel\t"
                + (T - 1) + "\n", p.format());
    }

    @Test public void aFreezeAlsoSavesAStreakThatStartedOnDayZero() {
        LearnProgress p = good(LearnProgress.EMPTY, 0, 100).settled(2);
        assertEquals(1, p.freezes);
    }

    @Test public void withoutAnyDayReachedNoFreezeIsSpent() {
        assertEquals(2, LearnProgress.parse("points\t1000\ngels\t2\n").settled(3).freezes);
    }

    @Test public void aDayAlreadyReachedTodaySpendsNothingAndAddsNothing() {
        assertEquals(2, good(LearnProgress.EMPTY, T, 100).settled(T).freezes);
    }

    // --- levels

    @Test public void eachLevelAsksForAHundredPointsMoreThanTheLast() {
        assertEquals(1, Levels.level(0));
        assertEquals(1, Levels.level(-50));
        assertEquals(1, Levels.level(99));
        assertEquals(2, Levels.level(100));
        assertEquals(2, Levels.level(299));
        assertEquals(3, Levels.level(300));
        assertEquals(4, Levels.level(600));
        assertEquals(0.25, Levels.share(150), 1e-9);
        assertEquals(0.0, Levels.share(300), 1e-9);
        assertEquals("150 points encore", Levels.toNext(150));
    }

    // --- kept as text

    @Test public void progressIsKeptAsTextAndReadBack() {
        LearnProgress p = good(good(LearnProgress.EMPTY, T - 3, 50), T - 2, 2).settled(T);
        LearnProgress back = LearnProgress.parse(p.format());
        assertEquals(p.points, back.points);
        assertEquals(p.freezes, back.freezes);
        assertEquals(2, back.cards(T - 2));
        assertEquals(2, back.streak(T));
        assertEquals(p.format(), back.format());
    }

    @Test public void aDayNotReachedAndTheFreezesAreKeptToo() {
        assertEquals("points\t10\ngels\t0\njour\t" + T + "\t1\t0\n", good(LearnProgress.EMPTY, T, 1).format());
        assertEquals(2, LearnProgress.parse(good(LearnProgress.EMPTY, T, 100).format()).freezes);
    }

    @Test public void unreadableTextStartsFromNothing() {
        LearnProgress p = LearnProgress.parse("n'importe quoi\njour\tx\ty\tz\n\npoints\tbeaucoup\n");
        assertEquals(0, p.points);
        assertEquals(0, p.streak(T));
    }

    // --- reading: one game with the cards

    @Test public void aMinuteReadEarnsAsMuchAsACardKnown() {
        LearnProgress p = LearnProgress.EMPTY.read(seconds(T, 300), 20);
        assertEquals(50, p.points);
        assertEquals(5, p.minutes(T));
        assertEquals(0, p.minutes(T - 1));
        assertFalse(p.lit(T));
    }

    @Test public void lessThanAMinuteEarnsNothing() {
        LearnProgress p = LearnProgress.EMPTY.read(seconds(T, 59), 20);
        assertEquals(0, p.points);
        assertEquals(0, p.minutes(T));
    }

    @Test public void readingTheSameDayAgainEarnsOnlyTheNewMinutes() {
        LearnProgress p = LearnProgress.EMPTY.read(seconds(T, 300), 20).read(seconds(T, 600), 20);
        assertEquals(100, p.points);
        assertEquals(100, p.read(seconds(T, 600), 20).points);
        assertEquals(100, p.read(seconds(T, 300), 20).points);
        assertEquals(10, p.read(seconds(T, 300), 20).minutes(T));
    }

    @Test public void theReadingGoalAloneLightsTheDay() {
        LearnProgress p = LearnProgress.EMPTY.read(seconds(T, 1200), 20);
        assertTrue(p.lit(T));
        assertEquals(1, p.streak(T));
        assertFalse(LearnProgress.EMPTY.read(seconds(T, 1199), 20).lit(T));
    }

    @Test public void aDayCountsByReadingOrByCards() {
        LearnProgress p = good(LearnProgress.EMPTY, T - 1, GOAL).read(seconds(T, 1200), 20);
        assertEquals(2, p.streak(T));
    }

    @Test public void manyDaysOfReadingAreTakenAtOnce() {
        Map<Long, Long> days = new TreeMap<>();
        days.put(T - 1, 1200L);
        days.put(T, 60L);
        LearnProgress p = LearnProgress.EMPTY.read(days, 20);
        assertEquals(210, p.points);
        assertEquals(1, p.streak(T));
    }

    @Test public void aReadDayStaysReachedWhenTheReadingGoalIsRaisedAndIsReachedWhenItIsLowered() {
        assertTrue(LearnProgress.EMPTY.read(seconds(T, 1200), 20).read(seconds(T, 1200), 30).lit(T));
        assertTrue(LearnProgress.EMPTY.read(seconds(T, 600), 20).read(seconds(T, 600), 10).lit(T));
    }

    @Test public void readingEarnsFreezesLikeCards() {
        assertEquals(0, LearnProgress.EMPTY.read(seconds(T, 49 * 60), 20).freezes);
        assertEquals(1, LearnProgress.EMPTY.read(seconds(T, 50 * 60), 20).freezes);
        assertEquals(1, good(LearnProgress.EMPTY, T, 49).read(seconds(T, 60), 20).freezes);
    }

    @Test public void theMinutesReadAndTheDaysReachedByReadingAreKeptAsText() {
        LearnProgress p = LearnProgress.EMPTY.read(seconds(T, 1200), 20);
        assertEquals("points\t200\ngels\t0\njour\t" + T + "\t0\t1\nlu\t" + T + "\t20\n", p.format());
        LearnProgress back = LearnProgress.parse(p.format());
        assertTrue(back.lit(T));
        assertEquals(20, back.minutes(T));
        assertEquals(200, back.read(seconds(T, 1200), 20).points);
    }

    // --- for the statistics

    @Test public void theBestStreakIsTheLongestRunEverWithFrozenDaysJoiningIt() {
        LearnProgress p = LearnProgress.parse("jour\t" + (T - 9) + "\t2\t1\njour\t" + (T - 8) + "\t2\t1\n"
                + "jour\t" + (T - 5) + "\t2\t1\ngel\t" + (T - 4) + "\njour\t" + (T - 3) + "\t2\t1\n"
                + "jour\t" + (T - 2) + "\t2\t1\njour\t" + T + "\t2\t1\n");
        assertEquals(3, p.best());
        assertEquals(1, p.streak(T));
        assertEquals(0, LearnProgress.EMPTY.best());
    }

    @Test public void theCardsKnownAddUpOverAllDays() {
        assertEquals(5, good(good(LearnProgress.EMPTY, T - 3, 2), T, 3).cardsKnown());
        assertEquals(0, LearnProgress.EMPTY.cardsKnown());
    }
}
