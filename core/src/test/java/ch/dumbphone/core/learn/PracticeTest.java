package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.Test;

public class PracticeTest {
    private static List<Card> deck(int size) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < size; i++) cards.add(new Card("q" + i, "r" + i));
        return cards;
    }

    private static List<String> fronts(List<Choice> quiz) {
        List<String> fronts = new ArrayList<>();
        for (Choice c : quiz) fronts.add(c.card.front);
        return fronts;
    }

    // --- multiple choice

    @Test public void eachQuestionOffersItsAnswerAndThreeOthersOfTheDeck() {
        List<Choice> quiz = Choice.quiz(deck(6), new Random(1));
        assertEquals(6, quiz.size());
        for (Choice c : quiz) {
            assertEquals(4, c.options.size());
            assertEquals(4, new HashSet<>(c.options).size());
            assertTrue(c.options.contains(c.card.back));
            assertTrue(c.isRight(c.card.back));
        }
    }

    @Test public void onlyTheAnswerOfTheCardIsRight() {
        Choice c = Choice.quiz(deck(4), new Random(2)).get(0);
        for (String option : c.options) assertEquals(option.equals(c.card.back), c.isRight(option));
    }

    @Test public void aSmallDeckOffersAsManyAnswersAsItHas() {
        List<Choice> quiz = Choice.quiz(deck(2), new Random(3));
        assertEquals(2, quiz.size());
        assertEquals(2, quiz.get(0).options.size());
    }

    @Test public void aRoundHasTenQuestionsAtMostInAnOrderThatChanges() {
        List<Choice> a = Choice.quiz(deck(30), new Random(4));
        List<Choice> b = Choice.quiz(deck(30), new Random(5));
        assertEquals(Choice.ROUND, a.size());
        assertFalse(fronts(a).equals(fronts(b)));
        assertEquals(Choice.ROUND, new HashSet<>(fronts(a)).size());
    }

    @Test public void theOptionsAreShuffledSoTheAnswerIsNotAlwaysFirst() {
        int first = 0;
        List<Choice> quiz = Choice.quiz(deck(10), new Random(6));
        assertEquals(10, quiz.size());
        for (Choice c : quiz) if (c.options.get(0).equals(c.card.back)) first++;
        assertTrue(first < 10);
    }

    @Test public void twoCardsWithTheSameAnswerDoNotOfferItTwice() {
        List<Card> cards = Arrays.asList(new Card("chien", "dog"), new Card("toutou", "dog"), new Card("chat", "cat"));
        List<Choice> quiz = Choice.quiz(cards, new Random(7));
        assertEquals(3, quiz.size());
        assertEquals(2, quiz.get(0).options.size());
        for (Choice c : quiz) assertEquals(new HashSet<>(c.options).size(), c.options.size());
    }

    @Test public void withoutTwoDifferentAnswersThereIsNothingToAsk() {
        assertTrue(Choice.quiz(deck(1), new Random(8)).isEmpty());
        assertTrue(Choice.quiz(Arrays.asList(new Card("a", "x"), new Card("b", "x")), new Random(8)).isEmpty());
        assertTrue(Choice.quiz(Collections.<Card>emptyList(), new Random(8)).isEmpty());
    }

    // --- match

    @Test public void aMatchTakesSixCardsAndShufflesBothSides() {
        Match match = Match.of(deck(10), new Random(9));
        assertEquals(Match.PAIRS, match.fronts.size());
        assertEquals(Match.PAIRS, match.backs.size());
        List<String> backsOfFronts = new ArrayList<>();
        for (String front : match.fronts) backsOfFronts.add("r" + front.substring(1));
        assertEquals(new HashSet<>(backsOfFronts), new HashSet<>(match.backs));
        assertFalse(backsOfFronts.equals(match.backs));
    }

    @Test public void aSmallDeckIsMatchedWhole() {
        Match match = Match.of(deck(3), new Random(10));
        assertEquals(3, match.fronts.size());
    }

    @Test public void aQuestionGoesWithItsOwnAnswerOnly() {
        Match match = Match.of(deck(3), new Random(11));
        assertTrue(match.goes("q1", "r1"));
        assertFalse(match.goes("q1", "r2"));
        assertFalse(match.goes("q9", "r9"));
    }

    @Test public void twoQuestionsWithTheSameAnswerBothGoWithIt() {
        Match match = Match.of(Arrays.asList(new Card("chien", "dog"), new Card("toutou", "dog")), new Random(12));
        assertTrue(match.goes("chien", "dog"));
        assertTrue(match.goes("toutou", "dog"));
    }

    @Test public void withoutTwoCardsThereIsNothingToMatch() {
        assertTrue(Match.of(deck(1), new Random(13)).fronts.isEmpty());
    }
}
