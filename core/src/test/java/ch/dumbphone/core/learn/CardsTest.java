package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class CardsTest {
    private static final long TODAY = 20_000;

    private static CardState after(Grade... grades) {
        CardState state = CardState.NEW;
        for (Grade g : grades) state = Schedule.next(state, g, TODAY);
        return state;
    }

    // --- when a card comes back

    @Test public void aNewCardKnownComesBackTomorrowAnEasyOneInFourDays() {
        assertTrue(CardState.NEW.isNew());
        assertEquals(TODAY + 1, after(Grade.GOOD).due);
        assertEquals(TODAY + 4, after(Grade.EASY).due);
        assertFalse(after(Grade.GOOD).isNew());
    }

    @Test public void aKnownCardComesBackLaterEachTime() {
        assertEquals(3, after(Grade.GOOD, Grade.GOOD).interval);
        assertEquals(8, after(Grade.GOOD, Grade.GOOD, Grade.GOOD).interval);
        assertEquals(TODAY + 8, after(Grade.GOOD, Grade.GOOD, Grade.GOOD).due);
    }

    @Test public void aForgottenCardComesBackTodayAndGrowsSlowerAfter() {
        CardState forgotten = after(Grade.GOOD, Grade.GOOD, Grade.AGAIN);
        assertEquals(0, forgotten.interval);
        assertEquals(TODAY, forgotten.due);
        assertFalse(forgotten.isNew());
        assertEquals(2.3, forgotten.ease, 1e-9);
        assertEquals(1, Schedule.next(forgotten, Grade.GOOD, TODAY).interval);
    }

    @Test public void aHardCardComesBackALittleLaterAnEasyOneMuchLater() {
        CardState known = after(Grade.GOOD, Grade.GOOD, Grade.GOOD);
        assertEquals(10, Schedule.next(known, Grade.HARD, TODAY).interval);
        assertEquals(2.35, Schedule.next(known, Grade.HARD, TODAY).ease, 1e-9);
        assertEquals(26, Schedule.next(known, Grade.EASY, TODAY).interval);
        assertEquals(2.65, Schedule.next(known, Grade.EASY, TODAY).ease, 1e-9);
        assertEquals(1, Schedule.next(CardState.NEW, Grade.HARD, TODAY).interval);
    }

    @Test public void easeNeverFallsUnderItsFloor() {
        CardState state = CardState.NEW;
        for (int i = 0; i < 20; i++) state = Schedule.next(state, Grade.AGAIN, TODAY);
        assertEquals(1.3, state.ease, 1e-9);
    }

    @Test public void eachAnswerSaysWhenTheCardComesBack() {
        CardState known = after(Grade.GOOD, Grade.GOOD, Grade.GOOD);
        assertEquals("aujourd'hui", Schedule.wait(known, Grade.AGAIN));
        assertEquals("10 j", Schedule.wait(known, Grade.HARD));
        assertEquals("1 j", Schedule.wait(CardState.NEW, Grade.GOOD));
        assertEquals("2 mois", Schedule.wait(new CardState(30, 2.5, TODAY), Grade.GOOD));
        assertEquals("1 an", Schedule.wait(new CardState(200, 2.5, TODAY), Grade.GOOD));
        assertEquals("2 ans", Schedule.wait(new CardState(300, 2.5, TODAY), Grade.GOOD));
    }

    @Test public void theSecondGoodAnswerWaitsThreeDaysWhateverTheEase() {
        assertEquals("3 j", Schedule.wait(new CardState(1, 1.3, TODAY), Grade.GOOD));
    }

    @Test public void aMonthStartsAtThirtyDaysAndAYearAtThreeHundredSixtyFive() {
        assertEquals("29 j", Schedule.wait(new CardState(29, 1.0, TODAY), Grade.GOOD));
        assertEquals("1 mois", Schedule.wait(new CardState(20, 1.5, TODAY), Grade.GOOD));
        assertEquals("12 mois", Schedule.wait(new CardState(364, 1.0, TODAY), Grade.GOOD));
        assertEquals("1 an", Schedule.wait(new CardState(146, 2.5, TODAY), Grade.GOOD));
    }

    // --- a deck as text

    @Test public void aDeckIsReadFromTabsSemicolonsOrCommas() {
        List<Card> tabs = DeckText.parse("chien\tdog\r\nchat\tcat\n\n  \n");
        assertEquals(2, tabs.size());
        assertEquals("chien", tabs.get(0).front);
        assertEquals("cat", tabs.get(1).back);
        assertEquals("dog", DeckText.parse("chien;dog").get(0).back);
        assertEquals("dog", DeckText.parse("chien,dog").get(0).back);
    }

    @Test public void aTabWinsOverCommasInTheText() {
        Card card = DeckText.parse("bonjour, salut\thello, hi").get(0);
        assertEquals("bonjour, salut", card.front);
        assertEquals("hello, hi", card.back);
    }

    @Test public void quotesKeepASeparatorInsideAField() {
        Card card = DeckText.parse("\"bonjour, salut\",\"hello \"\"you\"\"\"").get(0);
        assertEquals("bonjour, salut", card.front);
        assertEquals("hello \"you\"", card.back);
    }

    @Test public void aLineWithoutAnswerOrQuestionIsLeftOut() {
        assertEquals(0, DeckText.parse("seul\n\tdog\nchien\t  ").size());
    }

    @Test public void aDeckIsWrittenWithTabsAndReadBack() {
        List<Card> cards = Arrays.asList(new Card("chien", "dog"), new Card("deux\tmots\nici", "two words"));
        String text = DeckText.format(cards);
        assertEquals("chien\tdog\ndeux mots ici\ttwo words\n", text);
        assertEquals("deux mots ici", DeckText.parse(text).get(1).front);
    }

    // --- what each card remembers

    @Test public void statesAreKeptByQuestionAndReadBack() {
        Map<String, CardState> states = new HashMap<>();
        states.put("chien", after(Grade.GOOD, Grade.GOOD));
        Map<String, CardState> back = DeckStates.parse(DeckStates.format(states));
        assertEquals(3, back.get("chien").interval);
        assertEquals(TODAY + 3, back.get("chien").due);
        assertEquals(2.5, back.get("chien").ease, 1e-9);
        assertTrue(DeckStates.parse("n'importe quoi\nchien\tx\ty\tz\n").isEmpty());
        assertTrue(DeckStates.parse("").isEmpty());
    }

    // --- today's cards

    private static final List<Card> DECK = Arrays.asList(new Card("a", "1"), new Card("b", "2"), new Card("c", "3"),
            new Card("d", "4"), new Card("e", "5"));

    private static List<String> fronts(List<Card> cards) {
        List<String> fronts = new ArrayList<>();
        for (Card c : cards) fronts.add(c.front);
        return fronts;
    }

    @Test public void todayHoldsTheCardsDueThenAFewNewOnes() {
        Map<String, CardState> states = new HashMap<>();
        states.put("b", new CardState(3, 2.5, TODAY));
        states.put("d", new CardState(5, 2.5, TODAY - 2));
        states.put("e", new CardState(9, 2.5, TODAY + 1));
        assertEquals(Arrays.asList("d", "b", "a"), fronts(Session.today(DECK, states, TODAY, 1)));
        assertEquals(Arrays.asList("d", "b", "a", "c"), fronts(Session.today(DECK, states, TODAY, 10)));
        assertEquals(Arrays.asList("d", "b"), fronts(Session.today(DECK, states, TODAY, 0)));
    }

    @Test public void aDeckSaysHowManyCardsWaitToday() {
        Map<String, CardState> states = new HashMap<>();
        states.put("b", new CardState(3, 2.5, TODAY));
        assertEquals("1 à revoir  ·  4 nouvelles", Session.waiting(DECK, states, TODAY));
        assertEquals("5 nouvelles", Session.waiting(DECK, Collections.<String, CardState>emptyMap(), TODAY));
        states.put("b", new CardState(3, 2.5, TODAY + 1));
        for (String f : Arrays.asList("a", "c", "d", "e")) states.put(f, new CardState(3, 2.5, TODAY + 2));
        assertEquals("À jour", Session.waiting(DECK, states, TODAY));
        assertEquals("Vide", Session.waiting(Collections.<Card>emptyList(), states, TODAY));
    }

    @Test public void aDeckSaysHowManyCardsItHoldsInTheRightNumber() {
        assertEquals("Aucune carte", Session.count(0));
        assertEquals("1 carte", Session.count(1));
        assertEquals("2 cartes", Session.count(2));
    }

    @Test public void deletingADeckSaysWhatGoesWithIt() {
        assertEquals("« Mots » sera effacé.", Session.deletion("Mots", 0));
        assertEquals("« Mots » et 1 carte seront effacés.", Session.deletion("Mots", 1));
        assertEquals("« Mots » et 12 cartes seront effacés.", Session.deletion("Mots", 12));
    }

    @Test public void oneNewCardIsSaidInTheSingularAndNoNewCardIsNotSaid() {
        Map<String, CardState> states = new HashMap<>();
        for (String f : Arrays.asList("a", "b")) states.put(f, new CardState(3, 2.5, TODAY));
        for (String f : Arrays.asList("c", "d")) states.put(f, new CardState(3, 2.5, TODAY + 2));
        assertEquals("2 à revoir  ·  1 nouvelle", Session.waiting(DECK, states, TODAY));
        for (String f : Arrays.asList("c", "d", "e")) states.put(f, new CardState(3, 2.5, TODAY));
        assertEquals("5 à revoir", Session.waiting(DECK, states, TODAY));
    }
}
