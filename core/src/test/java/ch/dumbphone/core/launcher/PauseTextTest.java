package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PauseTextTest {
    @Test public void namesTheApp() {
        assertEquals("Respire. Tu ouvres Chrome.", PauseText.title("Chrome"));
    }

    @Test public void saysWhatIsLeftOfTodaysReading() {
        assertEquals("Tu as lu 18 minutes aujourd'hui.\nIl te manque 2 minutes pour ton objectif.", PauseText.reading(18, 20));
        assertEquals("Tu as lu 1 minute aujourd'hui.\nIl te manque 1 minute pour ton objectif.", PauseText.reading(1, 2));
        assertEquals("Tu n'as pas encore lu aujourd'hui.\nIl te manque 20 minutes pour ton objectif.", PauseText.reading(0, 20));
        assertEquals("Tu as lu 25 minutes aujourd'hui.\nObjectif atteint.", PauseText.reading(25, 20));
        assertEquals("Tu as lu 20 minutes aujourd'hui.\nObjectif atteint.", PauseText.reading(20, 20));
    }

    @Test public void offersToReadWhatIsMissing() {
        assertEquals("Lire 2 minutes à la place", PauseText.readInstead(18, 20));
        assertEquals("Lire 1 minute à la place", PauseText.readInstead(19, 20));
        assertEquals("Lire à la place", PauseText.readInstead(20, 20));
    }

    @Test public void theOpenButtonCountsDown() {
        assertEquals("Ouvrir Chrome (dans 6 s)", PauseText.open("Chrome", 6));
        assertEquals("Ouvrir Chrome (dans 1 s)", PauseText.open("Chrome", 1));
        assertEquals("Ouvrir Chrome", PauseText.open("Chrome", 0));
    }
}
