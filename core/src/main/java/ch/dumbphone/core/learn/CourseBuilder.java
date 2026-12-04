package ch.dumbphone.core.learn;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Turns a raw corpus of translated sentence pairs into a beginner course: short sentences, in an order where
 * each one brings at most one new word. Run once on the PC to prepare the course files.
 */
public final class CourseBuilder {
    /** A sentence to learn is short, but more than a lone word. */
    static final int MIN_TARGET_WORDS = 2;
    static final int MAX_TARGET_WORDS = 6;
    /** Its French may be one word, and a little longer than the sentence it translates. */
    static final int MIN_FRENCH_WORDS = 1;
    static final int MAX_FRENCH_WORDS = 8;
    /** What fits on the small screen, for either side. */
    static final int MAX_LENGTH = 60;
    /** A sentence brings at most this many words not yet known... */
    static final int NEW_WORDS = 1;
    /** ...but the first one, when no word is known yet, may bring this many. */
    static final int NEW_WORDS_AT_START = 2;
    /** Numbers are not words to learn; a tab or a double quote would break the deck file. */
    private static final Pattern UNWANTED = Pattern.compile("[\\p{Nd}\\t\"]");
    private static final String UTF_8 = "UTF-8";

    private CourseBuilder() {}

    /**
     * At most {@code max} of the corpus pairs (French in front, the language learnt behind), in learning order:
     * the suitable ones, without duplicates, sentences of common words first, each bringing at most one new word.
     */
    public static List<Card> build(List<Card> pairs, int max) {
        List<Sentence> sentences = sentences(withoutDuplicates(suitable(pairs)));
        Collections.sort(sentences, BY_EASE);
        return inLearningOrder(sentences, max);
    }

    // --- which pairs are kept

    private static List<Card> suitable(List<Card> pairs) {
        List<Card> suitable = new ArrayList<>();
        for (Card pair : pairs) if (isSuitable(pair)) suitable.add(pair);
        return suitable;
    }

    private static boolean isSuitable(Card pair) {
        return isClean(pair.front) && isClean(pair.back)
                && hasWords(pair.back, MIN_TARGET_WORDS, MAX_TARGET_WORDS)
                && hasWords(pair.front, MIN_FRENCH_WORDS, MAX_FRENCH_WORDS);
    }

    /** Short enough, and without a digit, a tab or a double quote. */
    private static boolean isClean(String sentence) {
        return sentence.length() <= MAX_LENGTH && !UNWANTED.matcher(sentence).find();
    }

    private static boolean hasWords(String sentence, int min, int max) {
        int count = Words.of(sentence).size();
        return count >= min && count <= max;
    }

    /** The first pair of each target sentence and of each French sentence, compared by their plain words. */
    private static List<Card> withoutDuplicates(List<Card> pairs) {
        Set<String> targets = new HashSet<>();
        Set<String> french = new HashSet<>();
        List<Card> unique = new ArrayList<>();
        for (Card pair : pairs) if (isFirst(pair, targets, french)) unique.add(pair);
        return unique;
    }

    /** Remembers the pair's two sides when neither was seen: a dropped pair hides nothing. */
    private static boolean isFirst(Card pair, Set<String> targets, Set<String> french) {
        String target = Words.plain(pair.back);
        String front = Words.plain(pair.front);
        if (targets.contains(target) || french.contains(front)) return false;
        targets.add(target);
        french.add(front);
        return true;
    }

    // --- the learning order

    /** A kept pair with what the order needs: its plain target, all its words, the distinct ones, how common they are. */
    private static final class Sentence {
        final Card pair;
        final String plain;
        final String[] all;
        final Set<String> words;
        int rarest;

        Sentence(Card pair) {
            this.pair = pair;
            plain = Words.plain(pair.back);
            all = plain.split(" ");
            words = new HashSet<>(Arrays.asList(all));
        }
    }

    /** Sentences whose rarest word is the most common first, then the shortest, then by alphabet. */
    private static final Comparator<Sentence> BY_EASE = (a, b) -> easier(a, b);

    private static int easier(Sentence a, Sentence b) {
        if (a.rarest != b.rarest) return b.rarest - a.rarest;
        if (a.all.length != b.all.length) return a.all.length - b.all.length;
        return a.plain.compareTo(b.plain);
    }

    private static List<Sentence> sentences(List<Card> pairs) {
        List<Sentence> sentences = new ArrayList<>();
        for (Card pair : pairs) sentences.add(new Sentence(pair));
        Map<String, Integer> frequencies = frequencies(sentences);
        for (Sentence sentence : sentences) sentence.rarest = rarest(sentence, frequencies);
        return sentences;
    }

    /** How often each word occurs among the target sentences. */
    private static Map<String, Integer> frequencies(List<Sentence> sentences) {
        Map<String, Integer> frequencies = new HashMap<>();
        for (Sentence sentence : sentences) {
            for (String word : sentence.all) count(frequencies, word);
        }
        return frequencies;
    }

    private static void count(Map<String, Integer> frequencies, String word) {
        Integer count = frequencies.get(word);
        frequencies.put(word, count == null ? 1 : count + 1);
    }

    private static int rarest(Sentence sentence, Map<String, Integer> frequencies) {
        int rarest = Integer.MAX_VALUE;
        for (String word : sentence.words) rarest = Math.min(rarest, frequencies.get(word));
        return rarest;
    }

    /** Pass after pass over the sorted sentences, until the course is full or a pass takes nothing. */
    private static List<Card> inLearningOrder(List<Sentence> sentences, int max) {
        List<Card> course = new ArrayList<>();
        Set<String> known = new HashSet<>();
        List<Sentence> remaining = sentences;
        int before = -1;
        while (course.size() < max && course.size() > before) {
            before = course.size();
            remaining = pass(remaining, known, course, max);
        }
        return course;
    }

    /** Takes each sentence that can be learnt now, its words known at once; gives back the ones left. */
    private static List<Sentence> pass(List<Sentence> remaining, Set<String> known, List<Card> course, int max) {
        List<Sentence> left = new ArrayList<>();
        for (Sentence sentence : remaining) {
            if (course.size() >= max) break;
            if (!take(sentence, known, course)) left.add(sentence);
        }
        return left;
    }

    private static boolean take(Sentence sentence, Set<String> known, List<Card> course) {
        if (newWords(sentence, known) > (known.isEmpty() ? NEW_WORDS_AT_START : NEW_WORDS)) return false;
        course.add(sentence.pair);
        known.addAll(sentence.words);
        return true;
    }

    private static int newWords(Sentence sentence, Set<String> known) {
        int count = 0;
        for (String word : sentence.words) if (!known.contains(word)) count++;
        return count;
    }

    // --- reading the corpus

    /**
     * The pairs of two texts with one sentence per line, aligned line by line (the "moses" format): French in
     * front, the language learnt behind. Lines beyond the shorter text and pairs with a blank side are ignored.
     */
    public static List<Card> pairs(String targetLines, String frenchLines) {
        String[] targets = targetLines.split("\r?\n");
        String[] french = frenchLines.split("\r?\n");
        List<Card> pairs = new ArrayList<>();
        for (int i = 0; i < Math.min(targets.length, french.length); i++) addPair(pairs, french[i].trim(), targets[i].trim());
        return pairs;
    }

    private static void addPair(List<Card> pairs, String french, String target) {
        if (!french.isEmpty() && !target.isEmpty()) pairs.add(new Card(french, target));
    }

    /** Arguments: targetFile frenchFile outFile max. Writes the course as a deck file. */
    public static void main(String[] args) throws IOException {
        List<Card> pairs = pairs(read(args[0]), read(args[1]));
        List<Card> course = build(pairs, Integer.parseInt(args[3]));
        write(args[2], DeckText.format(course));
        System.out.println(pairs.size() + " pairs read, " + course.size() + " written to " + args[2]);
    }

    private static String read(String file) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[1 << 16];
        try (InputStream in = new FileInputStream(file)) {
            for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) bytes.write(buffer, 0, n);
        }
        return bytes.toString(UTF_8);
    }

    private static void write(String file, String text) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes(UTF_8));
        }
    }
}
