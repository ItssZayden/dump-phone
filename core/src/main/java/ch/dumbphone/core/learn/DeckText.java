package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.List;

/**
 * A deck as a text file, one card per line: question, separator, answer. The separator is a tab when the line
 * has one (the app's own format, and Quizlet's export), else a semicolon, else a comma; double quotes keep a
 * separator inside a field.
 */
public final class DeckText {
    private DeckText() {}

    public static List<Card> parse(String text) {
        List<Card> cards = new ArrayList<>();
        for (String line : text.split("\r?\n")) addCard(cards, fields(line));
        return cards;
    }

    /** A line needs a question and an answer. */
    private static void addCard(List<Card> cards, List<String> fields) {
        if (fields.size() < 2 || fields.get(0).isEmpty() || fields.get(1).isEmpty()) return;
        cards.add(new Card(fields.get(0), fields.get(1)));
    }

    private static char separator(String line) {
        if (line.indexOf('\t') >= 0) return '\t';
        return line.indexOf(';') >= 0 ? ';' : ',';
    }

    /** The line cut at its separators, each field trimmed; inside quotes, "" stands for one quote. */
    private static List<String> fields(String line) {
        char separator = separator(line);
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                boolean doubled = quoted && i + 1 < line.length() && line.charAt(i + 1) == '"';
                if (doubled) field.append(line.charAt(++i)); else quoted = !quoted;
            } else if (c == separator && !quoted) {
                fields.add(field.toString().trim());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        fields.add(field.toString().trim());
        return fields;
    }

    /** The app's own format: a tab between question and answer; tabs and line ends inside them become spaces. */
    public static String format(List<Card> cards) {
        StringBuilder text = new StringBuilder();
        for (Card card : cards) text.append(oneLine(card.front)).append('\t').append(oneLine(card.back)).append('\n');
        return text.toString();
    }

    static String oneLine(String text) {
        return text.replaceAll("[\\t\\r\\n]+", " ").trim();
    }
}
