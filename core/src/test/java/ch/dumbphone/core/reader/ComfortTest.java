package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ComfortTest {
    private static final Comfort START = Comfort.DEFAULT;

    @Test public void atFirstTheDayThemeTheSystemLightNoAutomaticPageAndPortrait() {
        assertEquals("Nuit : non", START.nightLabel());
        assertEquals("Lumière : auto", START.lightLabel());
        assertEquals("Page auto : non", START.turnLabel());
        assertEquals("Paysage : non", START.landscapeLabel());
        assertEquals(-1f, START.brightness(), 0);
        assertEquals(0, START.turnMillis());
        assertFalse(START.landscape);
    }

    @Test public void eachTapGoesToTheNextStepAndAfterTheLastBackToTheFirst() {
        Comfort c = START.nextNight().nextLight().nextTurn().nextLandscape();
        assertEquals("Nuit : oui", c.nightLabel());
        assertEquals("Lumière : 5 %", c.lightLabel());
        assertEquals("Page auto : 15 s", c.turnLabel());
        assertEquals("Paysage : oui", c.landscapeLabel());
        assertEquals(0.05f, c.brightness(), 1e-6);
        assertEquals(15_000, c.turnMillis());
        assertTrue(c.landscape);
        assertEquals("Nuit : non", c.nextNight().nightLabel());
        assertEquals("Paysage : non", c.nextLandscape().landscapeLabel());
        Comfort light = START;
        for (int i = 0; i < Comfort.LIGHTS.length; i++) light = light.nextLight();
        assertEquals("Lumière : auto", light.lightLabel());
        Comfort turn = START;
        for (int i = 0; i < Comfort.TURNS.length; i++) turn = turn.nextTurn();
        assertEquals("Page auto : non", turn.turnLabel());
    }

    @Test public void eachChangeKeepsTheOthers() {
        Comfort c = START.nextNight().nextLight().nextLight().nextTurn().nextTurn().nextLandscape();
        assertEquals(c.encode(), Comfort.decode(c.encode()).encode());
        assertEquals("1 2 2 1", c.encode());
        assertEquals("Lumière : 15 %", c.nextNight().lightLabel());
        assertEquals("Page auto : 30 s", c.nextLight().turnLabel());
        assertEquals("Nuit : oui", c.nextTurn().nightLabel());
        assertEquals("Lumière : 15 %", c.nextLandscape().lightLabel());
    }

    @Test public void anythingUnreadableGivesTheDefaults() {
        assertEquals("0 0 0 0", Comfort.decode(null).encode());
        assertEquals("0 0 0 0", Comfort.decode("1 2 3").encode());
        assertEquals("0 0 0 0", Comfort.decode("1 x 3 0").encode());
        assertEquals("0 0 0 0", Comfort.decode("1 99 3 0").encode());
        assertEquals("0 0 0 0", Comfort.decode("1 2 99 0").encode());
        assertEquals("0 0 0 0", Comfort.decode("1 -1 3 0").encode());
        assertEquals("0 0 0 0", Comfort.decode("1 2 -1 0").encode());
        assertEquals("0 0 6 0", Comfort.decode("0 0 6 0").encode());
        assertEquals("0 0 0 0", Comfort.decode("1 7 3 0").encode());
        assertEquals("0 0 0 0", Comfort.decode("1 2 7 0").encode());
        assertEquals("0 6 0 0", Comfort.decode("0 6 0 0").encode());
        assertEquals("1 0 0 1", Comfort.decode("7 0 0 7").encode());
    }

    @Test public void atNightThePageIsBlackWithGreyLettersElseTheThemesColours() {
        Comfort night = START.nextNight();
        assertEquals(Comfort.NIGHT_BACKGROUND, night.background(0xFFFFFFFF));
        assertEquals(Comfort.NIGHT_TEXT, night.text(0xFF000000));
        assertEquals(Comfort.NIGHT_SECONDARY, night.secondary(0xFF6E6E73 + 1));
        assertEquals(0xFFFFFFFF, START.background(0xFFFFFFFF));
        assertEquals(0xFF000000, START.text(0xFF000000));
        assertEquals(0xFF123456, START.secondary(0xFF123456));
    }

    // --- the timer, for this reading only

    @Test public void theTimerGoesThroughItsStepsAndIsOffAfterTheLast() {
        assertEquals("Minuteur : non", Comfort.timerLabel(0));
        assertEquals("Minuteur : 15 min", Comfort.timerLabel(15));
        int minutes = 0;
        StringBuilder steps = new StringBuilder();
        for (int i = 0; i < Comfort.TIMERS.length; i++) {
            minutes = Comfort.nextTimer(minutes);
            steps.append(minutes).append(' ');
        }
        assertEquals("10 15 20 30 45 60 0 ", steps.toString());
        assertEquals(10, Comfort.nextTimer(7));
    }
    // --- chosen from a list, as KOReader's top menu does

    @Test public void eachStepCanBeChosenFromAListThatNamesThem() {
        Comfort c = START.withLight(3).withTurn(2).withNight(true).withLandscape(true);
        assertEquals("1 3 2 1", c.encode());
        assertEquals("0 3 2 1", c.withNight(false).encode());
        assertEquals("1 3 2 0", c.withLandscape(false).encode());
        assertEquals("Automatique", Comfort.lightLabels()[0]);
        assertEquals("30 %", Comfort.lightLabels()[3]);
        assertEquals(Comfort.LIGHTS.length, Comfort.lightLabels().length);
        assertEquals("Jamais", Comfort.turnLabels()[0]);
        assertEquals("2 min", Comfort.turnLabels()[6]);
        assertEquals("45 s", Comfort.turnLabels()[3]);
        assertEquals(Comfort.TURNS.length, Comfort.turnLabels().length);
        assertEquals("1 h", Comfort.timerLabels()[6]);
        assertEquals("10 min", Comfort.timerLabels()[1]);
        assertEquals("Désactivé", Comfort.timerLabels()[0]);
    }

    @Test public void aStepOutOfTheListKeepsTheCurrentOne() {
        assertEquals("0 0 0 0", START.withLight(Comfort.LIGHTS.length).withTurn(-1).encode());
    }
}
