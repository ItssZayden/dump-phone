package ch.dumbphone.core.learn;

import ch.dumbphone.core.Sorted;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The cards of a deck to go through today: those due, the longest overdue first, then a few new ones. */
public final class Session {
    private Session() {}

    public static List<Card> today(List<Card> deck, final Map<String, CardState> states, long today, int newCards) {
        List<Card> due = new ArrayList<>();
        List<Card> fresh = new ArrayList<>();
        for (Card card : deck) file(card, state(states, card), today, due, fresh);
        List<Card> session = Sorted.copy(due, (a, b) -> Long.compare(states.get(a.front).due, states.get(b.front).due));
        session.addAll(fresh.subList(0, Math.min(newCards, fresh.size())));
        return session;
    }

    private static CardState state(Map<String, CardState> states, Card card) {
        CardState kept = states.get(card.front);
        return kept == null ? CardState.NEW : kept;
    }

    private static void file(Card card, CardState state, long today, List<Card> due, List<Card> fresh) {
        if (state.isNew()) fresh.add(card);
        else if (state.due <= today) due.add(card);
    }

    /** Under a deck's name: how many cards wait today. */
    public static String waiting(List<Card> deck, Map<String, CardState> states, long today) {
        if (deck.isEmpty()) return "Vide";
        int all = today(deck, states, today, deck.size()).size();
        int due = today(deck, states, today, 0).size();
        if (all == 0) return "À jour";
        StringBuilder text = new StringBuilder();
        if (due > 0) text.append(due).append(" à revoir");
        if (all > due) text.append(due > 0 ? "  ·  " : "").append(all - due).append(all - due == 1 ? " nouvelle" : " nouvelles");
        return text.toString();
    }

    /** How many cards a deck holds, in words. */
    public static String count(int cards) {
        if (cards == 0) return "Aucune carte";
        return cards == 1 ? "1 carte" : cards + " cartes";
    }

    /** What deleting a deck takes away, to ask before. */
    public static String deletion(String name, int cards) {
        String deck = "« " + name + " »";
        return cards == 0 ? deck + " sera effacé." : deck + " et " + count(cards).toLowerCase() + " seront effacés.";
    }
}
