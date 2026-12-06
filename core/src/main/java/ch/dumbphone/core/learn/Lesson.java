package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** One lesson of a course: a few new sentences to present, then the exercises about them. */
public final class Lesson {
    /** New sentences per lesson. */
    public static final int NEW = 5;
    static final int REVIEWS = 3;
    static final int GAP_WORDS = 3;
    static final int SOUNDS = 2;
    /** A word worth saying has at least this many wrong readings to choose against. */
    static final int SOUND_WRONG = 2;

    /** The new sentences of this lesson, to present first. */
    public final List<Card> fresh;
    public final List<Exercise> exercises;

    private Lesson(List<Card> fresh, List<Exercise> exercises) {
        this.fresh = Collections.unmodifiableList(fresh);
        this.exercises = Collections.unmodifiableList(exercises);
    }

    /** How many lessons the course holds. */
    public static int count(List<Card> course) {
        return (course.size() + NEW - 1) / NEW;
    }

    /** Lesson number index, from 0, of a course said like it is written. */
    public static Lesson of(List<Card> course, int index) {
        return of(course, index, null);
    }

    /**
     * Lesson number index, from 0. The same lesson is always the same: build each new sentence; spell its longest
     * marked word, or else fill its gap; say two of its words when the course has a {@code pronunciation}; build
     * three earlier sentences again; and last, find the meaning of each new sentence.
     */
    public static Lesson of(List<Card> course, int index, Pronunciation pronunciation) {
        Random random = new Random(index);
        List<Card> fresh = slice(course, index * NEW, index * NEW + NEW);
        List<Card> soFar = slice(course, 0, index * NEW + NEW);
        List<String> known = words(soFar);
        List<Exercise> exercises = new ArrayList<>();
        for (Card pair : fresh) exercises.add(Exercise.build(pair, distractors(pair, known, random), random));
        for (Card pair : fresh) addFill(exercises, pair, known, letters(soFar), random);
        if (pronunciation != null) exercises.addAll(sounds(fresh, pronunciation, random));
        for (Card pair : reviews(slice(course, 0, index * NEW), random)) exercises.add(Exercise.build(pair, distractors(pair, known, random), random));
        for (Card pair : fresh) addMeaning(exercises, pair, fronts(soFar), random);
        return new Lesson(fresh, exercises);
    }

    /** A marked word to spell; else, in a sentence long enough, a word to find. */
    private static void addFill(List<Exercise> exercises, Card pair, List<String> known, Set<Character> seen, Random random) {
        Exercise spelling = Exercise.spelling(pair, seen, random);
        if (spelling != null) exercises.add(spelling);
        else if (Words.of(pair.back).size() >= GAP_WORDS) exercises.add(Exercise.gap(pair, distractors(pair, known, random), random));
    }

    /** Without another French sentence, there is nothing to choose from. */
    private static void addMeaning(List<Exercise> exercises, Card pair, List<String> fronts, Random random) {
        List<String> others = new ArrayList<>(fronts);
        others.remove(pair.front);
        if (!others.isEmpty()) exercises.add(Exercise.meaning(pair, others, random));
    }

    /** The letters of the target sentences, in small letters, a cedilla read as a comma. */
    private static Set<Character> letters(List<Card> pairs) {
        Set<Character> letters = new HashSet<>();
        for (Card pair : pairs) {
            for (char c : Spelling.canonical(pair.back.toLowerCase(Locale.ROOT)).toCharArray()) letters.add(c);
        }
        return letters;
    }

    /** The French sentences, each once. */
    private static List<String> fronts(List<Card> pairs) {
        Set<String> fronts = new LinkedHashSet<>();
        for (Card pair : pairs) fronts.add(pair.front);
        return new ArrayList<>(fronts);
    }

    /** Two words of the new sentences, each once, chosen at random among those a French reader could say wrong. */
    private static List<Exercise> sounds(List<Card> fresh, Pronunciation pronunciation, Random random) {
        List<String> words = new ArrayList<>();
        List<Card> pairs = new ArrayList<>();
        for (Card pair : fresh) addSoundable(words, pairs, pair, pronunciation);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < words.size(); i++) order.add(i);
        List<Exercise> sounds = new ArrayList<>();
        for (int i : Exercise.first(Exercise.shuffled(order, random), SOUNDS)) {
            sounds.add(Exercise.sound(pairs.get(i), words.get(i), pronunciation, random));
        }
        return sounds;
    }

    private static void addSoundable(List<String> words, List<Card> pairs, Card pair, Pronunciation pronunciation) {
        for (String word : Words.plain(pair.back).split(" ")) {
            if (words.contains(word) || pronunciation.wrongReadings(word).size() < SOUND_WRONG) continue;
            words.add(word);
            pairs.add(pair);
        }
    }

    private static List<Card> slice(List<Card> course, int from, int to) {
        return new ArrayList<>(course.subList(within(course, from), within(course, to)));
    }

    private static int within(List<Card> course, int position) {
        return Math.max(0, Math.min(position, course.size()));
    }

    private static List<String> words(List<Card> pairs) {
        List<String> words = new ArrayList<>();
        for (Card pair : pairs) words.addAll(Words.of(pair.back));
        return words;
    }

    private static List<Card> reviews(List<Card> earlier, Random random) {
        Collections.shuffle(earlier, random);
        return earlier.subList(0, Math.min(REVIEWS, earlier.size()));
    }

    /** The known words that the pair's own sentence does not hold, each once, in a random order. */
    private static List<String> distractors(Card pair, List<String> known, Random random) {
        Set<String> taken = new HashSet<>();
        for (String own : Words.of(pair.back)) taken.add(lower(own));
        List<String> others = new ArrayList<>();
        for (String word : known) if (taken.add(lower(word))) others.add(word);
        Collections.shuffle(others, random);
        return others;
    }

    private static String lower(String word) {
        return word.toLowerCase(Locale.ROOT);
    }

    /** What the screen shows above a lesson. */
    public static String title(int index, int count) {
        return "Leçon " + (index + 1) + " sur " + count;
    }

    /** Under a course: the lesson it is at, or that it is finished. */
    public static String status(int done, int count) {
        return done >= count ? "Terminé  ·  " + count + " leçons" : title(done, count);
    }

    /** How far a course is, from 0 to 1. */
    public static double share(int done, int count) {
        return count == 0 ? 0 : Math.min(1.0, done / (double) count);
    }
}
