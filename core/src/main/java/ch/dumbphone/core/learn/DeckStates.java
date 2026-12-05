package ch.dumbphone.core.learn;

import java.util.HashMap;
import java.util.Map;

/** What the cards of a deck remember, kept as text: one line per card seen, "question, interval, ease, due day". */
public final class DeckStates {
    private DeckStates() {}

    public static String format(Map<String, CardState> states) {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, CardState> e : states.entrySet()) {
            CardState s = e.getValue();
            text.append(DeckText.oneLine(e.getKey())).append('\t').append(s.interval).append('\t').append(s.ease)
                    .append('\t').append(s.due).append('\n');
        }
        return text.toString();
    }

    /** A line that cannot be read is left out: its card starts again as new. */
    public static Map<String, CardState> parse(String text) {
        Map<String, CardState> states = new HashMap<>();
        for (String line : text.split("\n")) addState(states, line.split("\t"));
        return states;
    }

    private static void addState(Map<String, CardState> states, String[] parts) {
        if (parts.length != 4) return;
        try {
            states.put(parts[0], new CardState(Integer.parseInt(parts[1]), Double.parseDouble(parts[2]), Long.parseLong(parts[3])));
        } catch (NumberFormatException unreadable) {
            // the card starts again as new
        }
    }
}
