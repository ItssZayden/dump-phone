package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** A game of matching: a few questions and their answers, each side shuffled, to put back in pairs. */
public final class Match {
    /** The pairs of one game, at most. */
    public static final int PAIRS = 6;

    private final List<Card> pairs;
    public final List<String> fronts;
    public final List<String> backs;

    private Match(List<Card> pairs, Random random) {
        this.pairs = pairs;
        List<String> fronts = new ArrayList<>();
        List<String> backs = new ArrayList<>();
        for (Card card : pairs) {
            fronts.add(card.front);
            backs.add(card.back);
        }
        this.fronts = Collections.unmodifiableList(Exercise.shuffled(fronts, random));
        this.backs = Collections.unmodifiableList(Exercise.shuffled(backs, random));
    }

    /** Cards of the deck taken at random; one card alone is no game, so it gives an empty one. */
    public static Match of(List<Card> deck, Random random) {
        List<Card> cards = deck.size() < 2 ? new ArrayList<Card>() : Exercise.shuffled(new ArrayList<>(deck), random);
        return new Match(new ArrayList<>(Exercise.first(cards, PAIRS)), random);
    }

    /** Whether a card of the game has this question and this answer. */
    public boolean goes(String front, String back) {
        for (Card card : pairs) if (card.front.equals(front) && card.back.equals(back)) return true;
        return false;
    }
}
