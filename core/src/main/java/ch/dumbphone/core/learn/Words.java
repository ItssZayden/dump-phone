package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The words of a sentence, without the punctuation around them; what answers are compared by. */
public final class Words {
    private static final String EDGES = "^[\\p{Punct}«»…¿¡“”‘’\\s]+|[\\p{Punct}«»…¿¡“”‘’\\s]+$";

    private Words() {}

    /** The words in order; an apostrophe or a hyphen inside a word stays ("l'eau", "est-ce"). */
    public static List<String> of(String sentence) {
        List<String> words = new ArrayList<>();
        for (String token : sentence.trim().split("\\s+")) addWord(words, token.replaceAll(EDGES, ""));
        return words;
    }

    private static void addWord(List<String> words, String word) {
        if (!word.isEmpty()) words.add(word);
    }

    /** The sentence as compared: its words in lower case, one space between them; accents are kept. */
    public static String plain(String sentence) {
        StringBuilder plain = new StringBuilder();
        for (String word : of(sentence)) plain.append(plain.length() > 0 ? " " : "").append(word.toLowerCase(Locale.ROOT));
        return plain.toString();
    }
}
