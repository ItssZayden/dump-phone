package ch.dumbphone.core.learn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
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

    /** Lesson number index, from 0. The same lesson is always the same. */
    public static Lesson of(List<Card> course, int index) {
        Random random = new Random(index);
        List<Card> fresh = slice(course, index * NEW, index * NEW + NEW);
        List<String> known = words(slice(course, 0, index * NEW + NEW));
        List<Exercise> exercises = new ArrayList<>();
        for (Card pair : fresh) exercises.add(Exercise.build(pair, distractors(pair, known, random), random));
        for (Card pair : gapped(fresh)) exercises.add(Exercise.gap(pair, distractors(pair, known, random), random));
        for (Card pair : reviews(slice(course, 0, index * NEW), random)) exercises.add(Exercise.build(pair, distractors(pair, known, random), random));
        return new Lesson(fresh, exercises);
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

    /** The pairs long enough to hide a word of. */
    private static List<Card> gapped(List<Card> pairs) {
        List<Card> gapped = new ArrayList<>();
        for (Card pair : pairs) if (Words.of(pair.back).size() >= GAP_WORDS) gapped.add(pair);
        return gapped;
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
