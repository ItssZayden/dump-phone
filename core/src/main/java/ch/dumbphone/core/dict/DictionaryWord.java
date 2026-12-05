package ch.dumbphone.core.dict;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The spellings worth looking up for a word picked on the page, in groups, the most faithful group first. */
final class DictionaryWord {
    private static final Pattern ELISION = Pattern.compile("(?i)(?:qu|jusqu|lorsqu|puisqu|quoiqu|[cdjlmnst])'(.+)");

    private DictionaryWord() {}

    /**
     * "L’Homme" gives ["L'Homme", "l'homme"] then ["Homme", "homme"]: the word as printed and without capitals
     * (a capital may only start the sentence), then the same without an elided article or pronoun.
     */
    static List<List<String>> candidates(String picked) {
        String word = picked.replace("­", "").replace('’', '\'').replaceAll("^[-']+|[-']+$", "");
        List<List<String>> groups = new ArrayList<>();
        addBothCases(groups, word);
        Matcher elided = ELISION.matcher(word);
        if (elided.matches()) addBothCases(groups, elided.group(1));
        return groups;
    }

    private static void addBothCases(List<List<String>> groups, String word) {
        List<String> group = new ArrayList<>();
        group.add(word);
        String lower = word.toLowerCase(Locale.FRENCH);
        if (!lower.equals(word)) group.add(lower);
        if (!word.isEmpty()) groups.add(group);
    }
}
