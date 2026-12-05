package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

/** A question of multiple choice: a card's question, and its answer among a few others of the same deck. */
public final class Choice {
    /** The questions of one round, at most. */
    public static final int ROUND = 10;
    static final int OPTIONS = 4;

    public final Card card;
    /** The answers to pick from, shuffled. */
    public final List<String> options;

    private Choice(Card card, List<String> options) {
        this.card = card;
        this.options = Collections.unmodifiableList(options);
    }

    /**
     * A round of questions from cards of the deck taken at random. Each offers the card's answer and, as
     * distractors, other answers of the deck, never the same one twice. Without two different answers in the deck,
     * there is nothing to choose from: the round is empty.
     */
    public static List<Choice> quiz(List<Card> deck, Random random) {
        List<String> answers = new ArrayList<>(backs(deck));
        List<Choice> quiz = new ArrayList<>();
        if (answers.size() < 2) return quiz;
        for (Card card : Exercise.first(Exercise.shuffled(new ArrayList<>(deck), random), ROUND)) {
            quiz.add(new Choice(card, options(card, answers, random)));
        }
        return quiz;
    }

    private static LinkedHashSet<String> backs(List<Card> deck) {
        LinkedHashSet<String> backs = new LinkedHashSet<>();
        for (Card card : deck) backs.add(card.back);
        return backs;
    }

    private static List<String> options(Card card, List<String> answers, Random random) {
        List<String> others = new ArrayList<>(answers);
        others.remove(card.back);
        List<String> options = new ArrayList<>(Exercise.first(Exercise.shuffled(others, random), OPTIONS - 1));
        options.add(card.back);
        return Exercise.shuffled(options, random);
    }

    public boolean isRight(String option) {
        return option.equals(card.back);
    }
}
