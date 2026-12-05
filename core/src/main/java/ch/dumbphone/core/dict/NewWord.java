package ch.dumbphone.core.dict;

import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.DeckText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A word looked up while reading, kept as a card of Apprendre: the word on the front, its first definition, as
 * plain text and cut short, on the back. Cards go to a deck of Apprendre/Cartes; « Vocabulaire » is offered first.
 */
public final class NewWord {
    /** The longest back of a card, before its "…". */
    public static final int MOST = 300;
    public static final String VOCABULARY = "Vocabulaire";
    private static final Pattern TAG = Pattern.compile("<[^>]*>?");
    private static final Pattern ENTITY = Pattern.compile("&(#[0-9]{1,7}|#x[0-9a-fA-F]{1,6}|[a-z]{2,6});");

    private static final Map<String, String> NAMED = new HashMap<>();

    static {
        NAMED.put("amp", "&");
        NAMED.put("lt", "<");
        NAMED.put("gt", ">");
        NAMED.put("quot", "\"");
        NAMED.put("apos", "'");
        NAMED.put("nbsp", " ");
    }

    private NewWord() {}

    /** Null when the word is blank or no dictionary has text for it. */
    public static Card card(String word, List<Definition> found) {
        String front = word.trim();
        String back = found.isEmpty() ? "" : shortened(plain(found.get(0).html));
        return front.isEmpty() || back.isEmpty() ? null : new Card(front, back);
    }

    private static String shortened(String text) {
        if (text.length() <= MOST) return text;
        String cut = text.substring(0, MOST);
        int space = cut.lastIndexOf(' ');
        return (space > 0 ? cut.substring(0, space) : cut) + " …";
    }

    /**
     * The text of some HTML: tags become spaces, entities their letters, runs of spaces one space; no space before
     * a full stop or a comma (a tag closed just before one).
     */
    public static String plain(String html) {
        Matcher entity = ENTITY.matcher(TAG.matcher(html).replaceAll(" "));
        StringBuffer out = new StringBuffer();
        while (entity.find()) entity.appendReplacement(out, Matcher.quoteReplacement(letter(entity.group(1))));
        return entity.appendTail(out).toString().replaceAll("[\\s ]+", " ").replaceAll(" ([.,])", "$1")
                .trim();
    }

    /** An entity's letter; a name not known stays as it is. */
    private static String letter(String name) {
        if (name.startsWith("#")) return number(name.substring(1));
        String named = NAMED.get(name);
        return named == null ? "&" + name + ";" : named;
    }

    /** "233" or "xE9": the letter of that number; none when no letter has it. */
    private static String number(String digits) {
        int code = digits.startsWith("x") ? Integer.parseInt(digits.substring(1), 16) : Integer.parseInt(digits);
        return Character.isValidCodePoint(code) ? new String(Character.toChars(code)) : "";
    }

    /** True when a card of the deck has this word on its front, whatever its case. */
    static boolean known(List<Card> deck, String word) {
        for (Card card : deck) {
            if (card.front.equalsIgnoreCase(word.trim())) return true;
        }
        return false;
    }

    /**
     * The deck's text with the card added on a line of its own, in Apprendre's format; null when the word is
     * already in the deck. The other lines stay as they are.
     */
    public static String withCard(String deckText, Card card) {
        if (known(DeckText.parse(deckText), card.front)) return null;
        String start = deckText.isEmpty() || deckText.endsWith("\n") ? deckText : deckText + "\n";
        return start + DeckText.format(Collections.singletonList(card));
    }

    /** The decks to choose from: those there are, with « Vocabulaire » first when there is none of that name. */
    public static List<String> decks(List<String> names) {
        List<String> decks = new ArrayList<>();
        if (!names.contains(VOCABULARY)) decks.add(VOCABULARY);
        decks.addAll(names);
        return decks;
    }
}
