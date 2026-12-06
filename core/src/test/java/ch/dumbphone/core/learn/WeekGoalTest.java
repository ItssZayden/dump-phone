package ch.dumbphone.core.learn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class WeekGoalTest {
    /** A Friday: its week started on Monday 19 996. */
    private static final long FRIDAY = 20_000;

    private static LearnProgress reached(long... days) {
        LearnProgress p = LearnProgress.EMPTY;
        for (long day : days) p = p.answered(day, Grade.GOOD, 1);
        return p;
    }

    @Test public void onlyTheDaysOfThisWeekCountFromMonday() {
        LearnProgress p = reached(FRIDAY - 5, FRIDAY - 4, FRIDAY - 2, FRIDAY, FRIDAY + 3);
        assertEquals(3, WeekGoal.days(p, FRIDAY));
        assertEquals(1, WeekGoal.days(p, FRIDAY - 4));
        assertEquals(1, WeekGoal.days(p, FRIDAY - 5));
        assertEquals(1, WeekGoal.days(p, FRIDAY + 3));
        assertEquals(0, WeekGoal.days(LearnProgress.EMPTY, FRIDAY));
    }

    @Test public void theLineSaysTheDaysAgainstTheGoal() {
        assertEquals("Semaine : 3 / 5 jours", WeekGoal.label(reached(FRIDAY - 4, FRIDAY - 2, FRIDAY), FRIDAY, 5));
        assertEquals("Semaine réussie : 3 / 3 jours", WeekGoal.label(reached(FRIDAY - 4, FRIDAY - 2, FRIDAY), FRIDAY, 3));
        assertEquals("Semaine : 0 / 5 jours", WeekGoal.label(LearnProgress.EMPTY, FRIDAY, 5));
        assertEquals(0.6, WeekGoal.share(reached(FRIDAY - 4, FRIDAY - 2, FRIDAY), FRIDAY, 5), 1e-9);
        assertEquals(1.0, WeekGoal.share(reached(FRIDAY - 4, FRIDAY - 2, FRIDAY), FRIDAY, 2), 1e-9);
    }

    @Test public void theGoalIsThreeToSevenDaysFiveUntilChosen() {
        assertArrayEquals(new int[] {3, 4, 5, 6, 7}, WeekGoal.GOALS);
        assertEquals(5, WeekGoal.USUAL);
        assertEquals(5, WeekGoal.parse("5"));
        assertEquals(7, WeekGoal.parse("7\n"));
        assertEquals(5, WeekGoal.parse("8"));
        assertEquals(5, WeekGoal.parse("x"));
        assertEquals(5, WeekGoal.parse(null));
    }

    @Test public void theEndsOfTheListAreGoalsToo() {
        assertEquals(3, WeekGoal.parse("3"));
        assertEquals(5, WeekGoal.parse("2"));
    }
}
