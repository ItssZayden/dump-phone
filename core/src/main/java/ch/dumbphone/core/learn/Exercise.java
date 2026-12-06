package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One question of a lesson: build the sentence from its words, find the word missing from it, find its meaning,
 * find how a word of it is written, or how a word of it is said.
 */
public final class Exercise {
    /** Each kind with the question shown above it. */
    public enum Kind {
        BUILD("Traduisez"),
        GAP("Trouvez le mot qui manque"),
        MEANING("Que veut dire cette phrase ?"),
        SPELLING("Comment s'écrit le mot qui manque ?"),
        SOUND("Comment se dit ce mot ?");

        public final String question;

        Kind(String question) {
            this.question = question;
        }
    }

    static final String HOLE = "___";
    static final int BUILD_DISTRACTORS = 2;
    static final int GAP_CHOICES = 4;
    static final int MEANING_CHOICES = 3;
    static final int SPELLING_CHOICES = 4;
    static final int SOUND_CHOICES = 3;

    public final Kind kind;
    /** The pair asked about. */
    public final Card phrase;
    /** What is shown: the French sentence to build, the target sentence (with its hole), or a word of it. */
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
        return choose(Kind.GAP, phrase, holed(phrase.back, missing), missing, distractors, GAP_CHOICES, random);
    }

    /** Find the French of the target sentence, among the French of other sentences. */
    static Exercise meaning(Card phrase, List<String> otherFronts, Random random) {
        return choose(Kind.MEANING, phrase, phrase.back, phrase.front, mixed(otherFronts, random), MEANING_CHOICES, random);
    }

    /**
     * Find how the longest marked word of the target sentence is written, hidden, among its wrong spellings with
     * the letters {@code seen} in the course; null when no word of the sentence has a mark.
     */
    static Exercise spelling(Card phrase, Set<Character> seen, Random random) {
        String word = longest(marked(Words.of(phrase.back)));
        if (word.isEmpty()) return null;
        String right = Spelling.canonical(word);
        return choose(Kind.SPELLING, phrase, holed(phrase.back, word), right, mixed(Spelling.variants(right, seen), random),
                SPELLING_CHOICES, random);
    }

    /** Find how {@code word}, of the target sentence, is said, among the ways a French reader would wrongly say it. */
    static Exercise sound(Card phrase, String word, Pronunciation pronunciation, Random random) {
        return choose(Kind.SOUND, phrase, word, pronunciation.respell(word), mixed(pronunciation.wrongReadings(word), random),
                SOUND_CHOICES, random);
    }

    private static List<String> mixed(List<String> others, Random random) {
        return shuffled(new ArrayList<>(others), random);
    }

    /** One tap answers: the right choice among the first few others, shuffled. */
    private static Exercise choose(Kind kind, Card phrase, String prompt, String right, List<String> others, int most,
                                   Random random) {
        List<String> choices = new ArrayList<>(first(others, most - 1));
        choices.add(right);
        return new Exercise(kind, phrase, prompt, shuffled(choices, random), right);
    }

    private static List<String> marked(List<String> words) {
        List<String> marked = new ArrayList<>();
        for (String word : words) if (Spelling.isMarked(word)) marked.add(word);
        return marked;
    }

    static <T> List<T> first(List<T> words, int most) {
        return words.subList(0, Math.min(most, words.size()));
    }

    static <T> List<T> shuffled(List<T> words, Random random) {
        Collections.shuffle(words, random);
        return words;
    }

    private static String longest(List<String> words) {
        String longest = "";
        for (String word : words) if (word.length() > longest.length()) longest = word;
        return longest;
    }

    /** The word's first place in the text where it stands alone, not inside a longer word. */
    private static String holed(String sentence, String word) {
        Matcher at = Pattern.compile("(?<!\\p{L})" + Pattern.quote(word) + "(?!\\p{L})").matcher(sentence);
        at.find();
        return sentence.substring(0, at.start()) + HOLE + sentence.substring(at.end());
    }

    /** Whether the words picked, in their order, are the answer; one pick answers the other kinds. */
    public boolean isRight(List<String> picked) {
        return kind != Kind.BUILD ? fills(picked) : Words.plain(joined(picked)).equals(Words.plain(phrase.back));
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
