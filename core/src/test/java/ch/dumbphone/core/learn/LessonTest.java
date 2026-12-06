package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.Test;

public class LessonTest {
    /** A course of pairs "fr0" -> "a0 bb0 ccc0", "fr1" -> "a1 bb1 ccc1"... */
    private static List<Card> course(int pairs) {
        List<Card> course = new ArrayList<>();
        for (int i = 0; i < pairs; i++) course.add(new Card("fr" + i, "a" + i + " bb" + i + " ccc" + i));
        return course;
    }

    // --- the lessons of a course

    @Test public void aCourseHoldsOneLessonPerFiveSentencesTheLastOneMayBeShort() {
        assertEquals(5, Lesson.NEW);
        assertEquals(0, Lesson.count(course(0)));
        assertEquals(1, Lesson.count(course(1)));
        assertEquals(2, Lesson.count(course(10)));
        assertEquals(3, Lesson.count(course(11)));
    }

    @Test public void aLessonPresentsTheNextFiveSentencesOfTheCourse() {
        List<Card> course = course(12);
        assertEquals(course.subList(0, 5), Lesson.of(course, 0).fresh);
        assertEquals(course.subList(5, 10), Lesson.of(course, 1).fresh);
    }

    @Test public void theLastLessonPresentsWhatIsLeft() {
        List<Card> course = course(12);
        assertEquals(course.subList(10, 12), Lesson.of(course, 2).fresh);
        assertTrue(Lesson.of(course, 3).fresh.isEmpty());
    }

    @Test public void theTitleCountsLessonsFromOne() {
        assertEquals("Leçon 3 sur 40", Lesson.title(2, 40));
    }

    @Test public void underACourseIsItsNextLessonOrThatItIsFinished() {
        assertEquals("Leçon 3 sur 40", Lesson.status(2, 40));
        assertEquals("Terminé  ·  40 leçons", Lesson.status(40, 40));
        assertEquals("Terminé  ·  40 leçons", Lesson.status(41, 40));
    }

    @Test public void howFarACourseIsGoesFromNothingToAll() {
        assertEquals(0.0, Lesson.share(0, 40), 1e-9);
        assertEquals(0.25, Lesson.share(10, 40), 1e-9);
        assertEquals(1.0, Lesson.share(41, 40), 1e-9);
        assertEquals(0.0, Lesson.share(0, 0), 1e-9);
    }

    // --- building the sentence from its words

    private static final Card CAT = new Card("Le chat boit de l'eau.", "The cat drinks water.");
    private static final Random ANY = new Random(1);

    private static List<String> sorted(List<String> words) {
        List<String> sorted = new ArrayList<>(words);
        Collections.sort(sorted);
        return sorted;
    }

    private static Exercise buildCat() {
        return Exercise.build(CAT, Arrays.asList("dog", "milk", "house"), new Random(1));
    }

    @Test public void aBuildExerciseShowsTheFrenchSentenceAndAnswersWithTheTarget() {
        Exercise build = buildCat();
        assertEquals(Exercise.Kind.BUILD, build.kind);
        assertSame(CAT, build.phrase);
        assertEquals("Le chat boit de l'eau.", build.prompt);
        assertEquals("The cat drinks water.", build.answer());
    }

    @Test public void aBuildExerciseOffersTheWordsOfTheSentenceAndTwoDistractors() {
        assertEquals(Arrays.asList("The", "cat", "dog", "drinks", "milk", "water"), sorted(buildCat().choices));
    }

    @Test public void aBuildExerciseOffersARepeatedWordOncePerOccurrence() {
        Exercise build = Exercise.build(new Card("Non, non !", "No, no!"), Collections.<String>emptyList(), ANY);
        assertEquals(Arrays.asList("No", "no"), sorted(build.choices));
    }

    @Test public void theChoicesAreShuffledByTheGivenRandom() {
        Card longOne = new Card("f", "one two three four five six seven eight nine ten");
        List<String> first = Exercise.build(longOne, Collections.<String>emptyList(), new Random(7)).choices;
        List<String> same = Exercise.build(longOne, Collections.<String>emptyList(), new Random(7)).choices;
        assertEquals(first, same);
        assertFalse(first.equals(Words.of(longOne.back)));
        assertEquals(sorted(Words.of(longOne.back)), sorted(first));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void theChoicesCannotBeChanged() {
        buildCat().choices.add("more");
    }

    @Test public void aBuiltSentenceIsRightInTheOrderOfTheTarget() {
        assertTrue(buildCat().isRight(Arrays.asList("The", "cat", "drinks", "water")));
        assertFalse(buildCat().isRight(Arrays.asList("The", "water", "drinks", "cat")));
        assertFalse(buildCat().isRight(Arrays.asList("The", "cat", "drinks")));
        assertFalse(buildCat().isRight(Collections.<String>emptyList()));
    }

    @Test public void aBuiltSentenceIgnoresCaseAndPunctuation() {
        assertTrue(buildCat().isRight(Arrays.asList("the", "CAT", "drinks,", "water!")));
    }

    @Test public void aBuiltSentenceDoesNotIgnoreAccents() {
        Exercise build = Exercise.build(new Card("Il est fatigué.", "Él está cansado."), Collections.<String>emptyList(), ANY);
        assertTrue(build.isRight(Arrays.asList("él", "está", "cansado")));
        assertFalse(build.isRight(Arrays.asList("el", "esta", "cansado")));
    }

    // --- finding the missing word

    private static Exercise gapCat() {
        return Exercise.gap(CAT, Arrays.asList("dog", "milk", "house", "tree"), new Random(1));
    }

    @Test public void aGapExerciseHidesTheLongestWordOfTheTarget() {
        Exercise gap = gapCat();
        assertEquals(Exercise.Kind.GAP, gap.kind);
        assertSame(CAT, gap.phrase);
        assertEquals("The cat ___ water.", gap.prompt);
        assertEquals("The cat drinks water.", gap.answer());
    }

    @Test public void aGapExerciseHidesTheFirstOfTheLongestWordsAndKeepsThePunctuation() {
        Exercise gap = Exercise.gap(new Card("f", "«Hello», dear world!"), Collections.<String>emptyList(), ANY);
        assertEquals("«___», dear world!", gap.prompt);
        assertEquals(Collections.singletonList("Hello"), gap.choices);
        Exercise last = Exercise.gap(new Card("f", "I am here, friend!"), Collections.<String>emptyList(), ANY);
        assertEquals("I am here, ___!", last.prompt);
    }

    @Test public void aGapExerciseOffersTheMissingWordAndThreeDistractors() {
        assertEquals(Arrays.asList("dog", "drinks", "house", "milk"), sorted(gapCat().choices));
    }

    @Test public void aGapExerciseOffersFewerWordsWhenThereAreFewDistractors() {
        Exercise gap = Exercise.gap(CAT, Collections.singletonList("dog"), ANY);
        assertEquals(Arrays.asList("dog", "drinks"), sorted(gap.choices));
    }

    @Test public void aGapIsFilledByTheMissingWordAloneInAnyCase() {
        assertTrue(gapCat().isRight(Collections.singletonList("drinks")));
        assertTrue(gapCat().isRight(Collections.singletonList("DRINKS")));
        assertFalse(gapCat().isRight(Collections.singletonList("milk")));
        assertFalse(gapCat().isRight(Arrays.asList("drinks", "milk")));
        assertFalse(gapCat().isRight(Arrays.asList("drinks", "drinks")));
        assertFalse(gapCat().isRight(Collections.<String>emptyList()));
    }

    // --- the exercises of a lesson

    private static List<String> asked(List<Exercise> exercises) {
        List<String> asked = new ArrayList<>();
        for (Exercise exercise : exercises) asked.add(exercise.kind + " " + exercise.phrase.front);
        return asked;
    }

    private static List<String> shown(Lesson lesson) {
        List<String> shown = new ArrayList<>();
        for (Exercise exercise : lesson.exercises) shown.add(exercise.kind + " " + exercise.prompt + " " + exercise.choices);
        return shown;
    }

    private static List<String> lower(List<String> words) {
        List<String> lower = new ArrayList<>();
        for (String word : words) lower.add(word.toLowerCase());
        return lower;
    }

    /** The choices that are not words of the exercise's own sentence. */
    private static List<String> distractors(Exercise exercise) {
        List<String> others = new ArrayList<>(exercise.choices);
        for (String own : Words.of(exercise.phrase.back)) others.remove(own);
        return others;
    }

    private static List<String> targetWords(List<Card> pairs) {
        List<String> words = new ArrayList<>();
        for (Card pair : pairs) words.addAll(Words.of(pair.back));
        return words;
    }

    @Test public void aLessonAsksToBuildEachNewSentenceThenToFillEachThenReviewsThreeThenAsksTheMeanings() {
        Lesson lesson = Lesson.of(course(12), 1);
        assertEquals(18, lesson.exercises.size());
        assertEquals(Arrays.asList("BUILD fr5", "BUILD fr6", "BUILD fr7", "BUILD fr8", "BUILD fr9",
                "GAP fr5", "GAP fr6", "GAP fr7", "GAP fr8", "GAP fr9"), asked(lesson.exercises.subList(0, 10)));
    }

    @Test public void theReviewsBuildDifferentSentencesOfEarlierLessons() {
        List<String> reviews = asked(Lesson.of(course(12), 1).exercises.subList(10, 13));
        List<String> earlier = Arrays.asList("BUILD fr0", "BUILD fr1", "BUILD fr2", "BUILD fr3", "BUILD fr4");
        assertTrue(earlier.containsAll(reviews));
        assertEquals(3, new java.util.HashSet<>(reviews).size());
    }

    @Test public void theReviewsAreChosenAtRandomAmongAllEarlierSentences() {
        List<String> reviews = asked(Lesson.of(course(50), 9).exercises.subList(10, 13));
        assertFalse(reviews.equals(Arrays.asList("BUILD fr0", "BUILD fr1", "BUILD fr2")));
        assertFalse(reviews.contains("BUILD fr45"));
    }

    @Test public void theFirstLessonHasNothingToReview() {
        assertEquals(Arrays.asList("BUILD fr0", "BUILD fr1", "BUILD fr2", "BUILD fr3", "BUILD fr4",
                "GAP fr0", "GAP fr1", "GAP fr2", "GAP fr3", "GAP fr4",
                "MEANING fr0", "MEANING fr1", "MEANING fr2", "MEANING fr3", "MEANING fr4"), asked(Lesson.of(course(12), 0).exercises));
    }

    @Test public void aShortLastLessonStillReviewsThree() {
        Lesson last = Lesson.of(course(12), 2);
        assertEquals(Arrays.asList("BUILD fr10", "BUILD fr11", "GAP fr10", "GAP fr11"), asked(last.exercises.subList(0, 4)));
        assertEquals(9, last.exercises.size());
    }

    @Test public void aSentenceOfTwoWordsHasNoGap() {
        List<Card> course = Arrays.asList(new Card("Bonjour.", "Good morning."), new Card("Je mange ici.", "I eat here."));
        assertEquals(Arrays.asList("BUILD Bonjour.", "BUILD Je mange ici.", "GAP Je mange ici.",
                "MEANING Bonjour.", "MEANING Je mange ici."),
                asked(Lesson.of(course, 0).exercises));
    }

    @Test public void aBuildOffersEveryWordOfItsSentenceAndTwoWordsOfTheCourseSoFar() {
        List<Card> course = course(12);
        List<String> soFar = targetWords(course.subList(0, 10));
        for (Exercise build : Lesson.of(course, 1).exercises.subList(0, 5)) {
            List<String> own = Words.of(build.phrase.back);
            assertTrue(build.choices.containsAll(own));
            assertEquals(own.size() + 2, build.choices.size());
            assertTrue(soFar.containsAll(distractors(build)));
            assertEquals(2, new java.util.HashSet<>(distractors(build)).size());
        }
    }

    @Test public void aGapOffersItsMissingWordAndThreeOtherWordsOfTheCourseSoFar() {
        List<Card> course = course(12);
        List<String> soFar = targetWords(course.subList(0, 10));
        for (Exercise gap : Lesson.of(course, 1).exercises.subList(5, 10)) {
            String missing = Words.of(gap.phrase.back).get(2);
            assertTrue(gap.choices.contains(missing));
            assertTrue(gap.isRight(Collections.singletonList(missing)));
            assertEquals(4, new java.util.HashSet<>(gap.choices).size());
            assertEquals(4, gap.choices.size());
            assertTrue(soFar.containsAll(gap.choices));
            assertEquals(3, distractors(gap).size());
        }
    }

    @Test public void aDistractorIsNeverAWordOfTheSentenceInAnyCaseNorOfferedTwice() {
        List<Card> course = Arrays.asList(new Card("f0", "The cat sleeps here."),
                new Card("f1", "the dog sleeps here."), new Card("f2", "THE cat eats here, Dog."));
        List<Exercise> exercises = Lesson.of(course, 0).exercises;
        assertEquals(Arrays.asList("The", "cat", "dog", "eats", "here", "sleeps"), sorted(exercises.get(0).choices));
        assertEquals(Arrays.asList("cat", "dog", "eats", "here", "sleeps", "the"), sorted(lower(exercises.get(1).choices)));
        assertEquals(Arrays.asList("dog", "eats", "sleeps"), sorted(exercises.get(3).choices));
    }

    @Test public void distractorsComeFromTheFirstSentenceOnAndFromTheWholeCurrentLesson() {
        List<Card> first = Arrays.asList(new Card("f0", "aa bb"), new Card("f1", "cc cc"));
        assertEquals(Arrays.asList("aa", "bb"), sorted(distractors(Lesson.of(first, 0).exercises.get(1))));
        List<Card> course = new ArrayList<>();
        for (int i = 0; i < 5; i++) course.add(new Card("f" + i, "aa aa"));
        course.add(new Card("f5", "bb cc"));
        course.add(new Card("f6", "dd ee"));
        for (Exercise build : Lesson.of(course, 1).exercises.subList(0, 2)) assertEquals(2, distractors(build).size());
    }

    @Test public void theSameLessonIsAlwaysTheSame() {
        List<Card> course = course(30);
        assertEquals(shown(Lesson.of(course, 4)), shown(Lesson.of(course, 4)));
        assertEquals(asked(Lesson.of(course, 4).exercises), asked(Lesson.of(course, 4).exercises));
    }

    @Test public void aCourseOfOneSentenceStillMakesALesson() {
        Lesson lesson = Lesson.of(course(1), 0);
        assertEquals(1, lesson.fresh.size());
        assertEquals(Arrays.asList("BUILD fr0", "GAP fr0"), asked(lesson.exercises));
        assertEquals(Arrays.asList("a0", "bb0", "ccc0"), sorted(lesson.exercises.get(0).choices));
        assertEquals(Collections.singletonList("ccc0"), lesson.exercises.get(1).choices);
        assertEquals("a0 bb0 ___", lesson.exercises.get(1).prompt);
    }

    @Test public void anEmptyCourseMakesAnEmptyLesson() {
        assertTrue(Lesson.of(course(0), 0).fresh.isEmpty());
        assertTrue(Lesson.of(course(0), 0).exercises.isEmpty());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void theNewSentencesCannotBeChanged() {
        Lesson.of(course(12), 0).fresh.clear();
    }

    @Test(expected = UnsupportedOperationException.class)
    public void theExercisesCannotBeChanged() {
        Lesson.of(course(12), 0).exercises.clear();
    }
}
