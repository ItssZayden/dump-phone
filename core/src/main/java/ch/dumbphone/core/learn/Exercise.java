package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** One question of a lesson: build the sentence from its words, or find the word missing from it. */
public final class Exercise {
    public enum Kind { BUILD, GAP }

    static final String HOLE = "___";
    static final int BUILD_DISTRACTORS = 2;
    static final int GAP_CHOICES = 4;

    public final Kind kind;
    /** The pair asked about. */
    public final Card phrase;
    /** What is shown: the French sentence to build, or the target sentence with its hole. */
    public final String prompt;
    /** The words to pick from, shuffled. */
    public final List<String> choices;
    private final String missing;

    private Exercise(Kind kind, Card phrase, String prompt, List<String> choices, String missing) {
        this.kind = kind;
        this.phrase = phrase;
        this.prompt = prompt;
        this.choices = Collections.unmodifiableList(choices);
        this.missing = missing;
    }

    /** Build the target sentence from its words, a few distractors among them. */
    static Exercise build(Card phrase, List<String> distractors, Random random) {
        List<String> choices = Words.of(phrase.back);
        choices.addAll(first(distractors, BUILD_DISTRACTORS));
        return new Exercise(Kind.BUILD, phrase, phrase.front, shuffled(choices, random), null);
    }

    /** Find the longest word of the target sentence, hidden, among a few distractors. */
    static Exercise gap(Card phrase, List<String> distractors, Random random) {
        String missing = longest(Words.of(phrase.back));
        List<String> choices = new ArrayList<>(first(distractors, GAP_CHOICES - 1));
        choices.add(missing);
        return new Exercise(Kind.GAP, phrase, holed(phrase.back, missing), shuffled(choices, random), missing);
    }

    private static List<String> first(List<String> words, int most) {
        return words.subList(0, Math.min(most, words.size()));
    }

    private static List<String> shuffled(List<String> words, Random random) {
        Collections.shuffle(words, random);
        return words;
    }

    private static String longest(List<String> words) {
        String longest = "";
        for (String word : words) if (word.length() > longest.length()) longest = word;
        return longest;
    }

    /** The longest word is never a part of a word before it, so its first place in the text is the word itself. */
    private static String holed(String sentence, String word) {
        int at = sentence.indexOf(word);
        return sentence.substring(0, at) + HOLE + sentence.substring(at + word.length());
    }

    /** Whether the words picked, in their order, are the answer. */
    public boolean isRight(List<String> picked) {
        return kind == Kind.GAP ? fills(picked) : Words.plain(joined(picked)).equals(Words.plain(phrase.back));
    }

    private boolean fills(List<String> picked) {
        return picked.size() == 1 && picked.get(0).equalsIgnoreCase(missing);
    }

    private static String joined(List<String> words) {
        StringBuilder joined = new StringBuilder();
        for (String word : words) joined.append(word).append(' ');
        return joined.toString();
    }

    /** The target sentence as written, to show after a mistake. */
    public String answer() {
        return phrase.back;
    }
}
