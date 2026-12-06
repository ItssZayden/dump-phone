package ch.dumbphone.core.learn;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class StreakReminderTest {
    private static final long T = 20_000;

    private static LearnProgress reached(long... days) {
        StringBuilder text = new StringBuilder();
        for (long day : days) text.append("jour\t").append(day).append("\t20\t1\n");
        return LearnProgress.parse(text.toString());
    }

    @Test public void aStreakNotYetKeptTodayIsInDanger() {
        assertEquals("Ta série de 3 jours est en danger : quelques cartes ou un peu de lecture avant minuit la gardent.",
                StreakReminder.text(reached(T - 3, T - 2, T - 1), T));
        assertEquals("Ta série de 1 jour est en danger : quelques cartes ou un peu de lecture avant minuit la gardent.",
                StreakReminder.text(reached(T - 1), T));
    }

    @Test public void nothingToSayWhenTheDayIsKeptOrThereIsNoStreak() {
        assertNull(StreakReminder.text(reached(T - 1, T), T));
        assertNull(StreakReminder.text(reached(T - 2), T));
        assertNull(StreakReminder.text(LearnProgress.EMPTY, T));
    }

    @Test public void theReminderComesAtEightPm() {
        assertEquals(20, StreakReminder.HOUR);
        assertEquals("Série en danger", StreakReminder.TITLE);
    }

    @Test public void cardsToReviewAreSaidWithTheStreakOrAlone() {
        String danger = StreakReminder.text(reached(T - 1), T);
        assertArrayEquals(new String[] {"Série en danger", danger + " 12 cartes à revoir aujourd'hui."},
                StreakReminder.note(reached(T - 1), T, 12));
        assertArrayEquals(new String[] {"Série en danger", danger}, StreakReminder.note(reached(T - 1), T, 0));
        assertArrayEquals(new String[] {"Cartes à revoir", "1 carte à revoir aujourd'hui."},
                StreakReminder.note(reached(T - 1, T), T, 1));
        assertNull(StreakReminder.note(reached(T - 1, T), T, 0));
    }
}
