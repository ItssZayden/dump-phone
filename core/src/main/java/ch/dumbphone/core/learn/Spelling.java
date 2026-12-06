package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Words written with marks (ă, ș, é, ñ…) and the ways they are wrongly written: a mark taken off, or changed for
 * another mark of the same letter seen in the course. Romanian "acasă" is wrongly written "acasa" or "acasâ".
 */
public final class Spelling {
    /** Each plain letter, then the same letter with its marks. */
    private static final String[] FAMILIES = {"aăâáà", "eéèê", "iîí", "oóô", "uúüû", "sș", "tț", "nñ", "cç"};

    private Spelling() {}

    /** The old Romanian letters with a cedilla, still common, are the ones with a comma. */
    public static String canonical(String text) {
        return text.replace('ş', 'ș').replace('ţ', 'ț').replace('Ş', 'Ș').replace('Ţ', 'Ț');
    }

    public static boolean isMarked(String word) {
        for (char c : canonical(word).toCharArray()) if (marked(c)) return true;
        return false;
    }

    /** The family of a marked letter: its plain letter first, then its marked forms; null for any other letter. */
    private static String family(char c) {
        char lower = Character.toLowerCase(c);
        for (String family : FAMILIES) if (family.indexOf(lower) > 0) return family;
        return null;
    }

    private static boolean marked(char c) {
        return family(c) != null;
    }

    /**
     * The word wrongly written, each once: all its marks taken off, then each mark alone taken off or changed for
     * another mark of {@code seen}, the letters of the course.
     */
    public static List<String> variants(String word, Set<Character> seen) {
        String right = canonical(word);
        List<String> variants = new ArrayList<>();
        if (!isMarked(right)) return variants;
        add(variants, right, stripped(right));
        for (int at = 0; at < right.length(); at++) addChanged(variants, right, at, seen);
        return variants;
    }

    private static void addChanged(List<String> variants, String right, int at, Set<Character> seen) {
        char c = right.charAt(at);
        if (!marked(c)) return;
        for (char other : family(c).toCharArray()) {
            if (other == family(c).charAt(0) || seen.contains(other)) add(variants, right, replaced(right, at, other));
        }
    }

    private static String replaced(String word, int at, char lower) {
        char letter = Character.isUpperCase(word.charAt(at)) ? Character.toUpperCase(lower) : lower;
        return word.substring(0, at) + letter + word.substring(at + 1);
    }

    private static String stripped(String word) {
        String plain = word;
        for (int at = 0; at < word.length(); at++) if (marked(word.charAt(at))) plain = replaced(plain, at, family(word.charAt(at)).charAt(0));
        return plain;
    }

    private static void add(List<String> variants, String right, String variant) {
        if (!variant.equals(right) && !variants.contains(variant)) variants.add(variant);
    }
}
