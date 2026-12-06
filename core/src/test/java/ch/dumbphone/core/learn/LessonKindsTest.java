package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.Test;

/** The exercises beyond building and filling: the meaning, the spelling and the sound. */
public class LessonKindsTest {
    private static final Random ANY = new Random(3);

    private static List<String> sorted(List<String> words) {
        List<String> sorted = new ArrayList<>(words);
        Collections.sort(sorted);
        return sorted;
    }

    private static Set<Character> letters(String text) {
        Set<Character> letters = new HashSet<>();
        for (char c : text.toCharArray()) letters.add(c);
        return letters;
    }

    @Test public void eachKindSaysWhatItAsks() {
        assertEquals("Traduisez", Exercise.Kind.BUILD.question);
        assertEquals("Trouvez le mot qui manque", Exercise.Kind.GAP.question);
        assertEquals("Que veut dire cette phrase ?", Exercise.Kind.MEANING.question);
        assertEquals("Comment s'écrit le mot qui manque ?", Exercise.Kind.SPELLING.question);
        assertEquals("Comment se dit ce mot ?", Exercise.Kind.SOUND.question);
    }

    // --- the meaning

    private static final Card HOME = new Card("Je suis à la maison.", "Sunt acasă.");

    @Test public void aMeaningShowsTheSentenceAndOffersItsFrenchAmongTwoOthers() {
        Exercise meaning = Exercise.meaning(HOME, Arrays.asList("Il pleut.", "Je mange.", "Viens ici."), ANY);
        assertEquals(Exercise.Kind.MEANING, meaning.kind);
        assertEquals("Sunt acasă.", meaning.prompt);
        assertEquals(3, meaning.choices.size());
        assertTrue(meaning.choices.contains("Je suis à la maison."));
        assertTrue(meaning.isRight(Collections.singletonList("Je suis à la maison.")));
        assertFalse(meaning.isRight(Collections.singletonList("Il pleut.")));
        assertEquals("Sunt acasă.", meaning.answer());
    }

    // --- the spelling

    @Test public void aWordWithoutMarksHasNoOtherSpelling() {
        assertFalse(Spelling.isMarked("sunt"));
        assertTrue(Spelling.variants("sunt", letters("ăâîșț")).isEmpty());
    }

    @Test public void theOtherSpellingsTakeOffOrChangeTheMarksSeenInTheCourse() {
        assertTrue(Spelling.isMarked("acasă"));
        assertEquals(Arrays.asList("acasa", "acasâ"), sorted(Spelling.variants("acasă", letters("ăâ"))));
        assertEquals(Collections.singletonList("acasa"), Spelling.variants("acasă", letters("ă")));
    }

    @Test public void aWordWithTwoMarksAlsoLosesEachAlone() {
        assertEquals(Arrays.asList("fata", "fată", "fața"), sorted(Spelling.variants("față", letters("ăț"))));
    }

    @Test public void aCapitalKeepsItsSize() {
        assertEquals(Collections.singletonList("Inteleg"), Spelling.variants("Înțeleg", letters("îț")).subList(0, 1));
        assertTrue(Spelling.variants("Înțeleg", letters("îț")).contains("Ințeleg"));
    }

    @Test public void theCedillaIsTheSameLetterAsTheComma() {
        assertEquals("și ața", Spelling.canonical("şi aţa"));
        assertEquals("ȘȚ", Spelling.canonical("ŞŢ"));
        assertFalse(Spelling.variants("şi", letters("ș")).contains("și"));
    }

    @Test public void aSpellingHidesTheLongestMarkedWordAndOffersItsOtherSpellings() {
        Exercise spelling = Exercise.spelling(new Card("Je ne comprends pas.", "Nu înțeleg acasă."), letters("ăâîșț"), ANY);
        assertEquals(Exercise.Kind.SPELLING, spelling.kind);
        assertEquals("Nu ___ acasă.", spelling.prompt);
        assertTrue(spelling.choices.contains("înțeleg"));
        assertEquals(4, spelling.choices.size());
        assertTrue(spelling.isRight(Collections.singletonList("înțeleg")));
        assertFalse(spelling.isRight(Collections.singletonList("înteleg")));
    }

    @Test public void aSpellingAnswersWithTheCommaWhenTheCourseHasACedilla() {
        Exercise spelling = Exercise.spelling(new Card("f", "Tu şi eu."), letters("ș"), ANY);
        assertEquals("Tu ___ eu.", spelling.prompt);
        assertEquals(Arrays.asList("si", "și"), sorted(spelling.choices));
        assertTrue(spelling.isRight(Collections.singletonList("și")));
    }

    @Test public void aSentenceWithoutMarksHasNoSpelling() {
        assertNull(Exercise.spelling(new Card("f", "Sunt Tom."), letters("ăș"), ANY));
    }

    // --- the sound

    @Test public void aSoundShowsAWordAndOffersHowItIsSaidAmongWrongReadings() {
        Exercise sound = Exercise.sound(new Card("Cinq.", "Cinci."), "cinci", Pronunciation.ROMANIAN, ANY);
        assertEquals(Exercise.Kind.SOUND, sound.kind);
        assertEquals("cinci", sound.prompt);
        assertEquals(3, sound.choices.size());
        assertTrue(sound.choices.contains("tchinntch'"));
        assertTrue(sound.isRight(Collections.singletonList("tchinntch'")));
        assertFalse(sound.isRight(Collections.singletonList("sinntch'")));
        assertEquals("Cinci.", sound.answer());
    }

    // --- in a lesson

    private static List<String> kinds(Lesson lesson) {
        List<String> kinds = new ArrayList<>();
        for (Exercise exercise : lesson.exercises) kinds.add(exercise.kind + " " + exercise.prompt);
        return kinds;
    }

    private static final List<Card> ROMANIAN = Arrays.asList(
            new Card("Je suis Tom.", "Sunt Tom."),
            new Card("Je suis à la maison.", "Sunt acasă."),
            new Card("Je ne comprends pas.", "Nu înțeleg."),
            new Card("Viens ici.", "Vino aici."),
            new Card("Il a cinq chats.", "El are cinci pisici."));

    @Test public void aLessonAsksTheMeaningOfEachNewSentenceLast() {
        List<String> kinds = kinds(Lesson.of(ROMANIAN, 0));
        assertEquals(Arrays.asList("MEANING Sunt Tom.", "MEANING Sunt acasă.", "MEANING Nu înțeleg.",
                "MEANING Vino aici.", "MEANING El are cinci pisici."), kinds.subList(kinds.size() - 5, kinds.size()));
    }

    @Test public void aMarkedSentenceIsSpelledInsteadOfFilledEvenWhenShort() {
        List<String> kinds = kinds(Lesson.of(ROMANIAN, 0));
        assertEquals(Arrays.asList("SPELLING Sunt ___.", "SPELLING Nu ___.", "GAP El are cinci ___."),
                kinds.subList(5, 8));
    }

    @Test public void aCourseWithAPronunciationAsksTwoSoundsAfterTheSpellings() {
        List<String> kinds = kinds(Lesson.of(ROMANIAN, 0, Pronunciation.ROMANIAN));
        assertTrue(kinds.get(8).startsWith("SOUND "));
        assertTrue(kinds.get(9).startsWith("SOUND "));
        assertTrue(kinds.get(10).startsWith("MEANING "));
        assertFalse(kinds(Lesson.of(ROMANIAN, 0)).toString().contains("SOUND"));
    }

    @Test public void theSoundsAreWordsOfTheNewSentencesWithTwoWrongReadings() {
        Lesson lesson = Lesson.of(ROMANIAN, 0, Pronunciation.ROMANIAN);
        for (Exercise sound : lesson.exercises.subList(8, 10)) {
            assertTrue(Words.plain(sound.phrase.back).contains(sound.prompt));
            assertEquals(3, sound.choices.size());
        }
        assertFalse(lesson.exercises.get(8).prompt.equals(lesson.exercises.get(9).prompt));
    }

    @Test public void aLessonWithOneWordWorthSayingAsksOneSound() {
        List<Card> course = Arrays.asList(new Card("Cinq.", "Cinci."), new Card("Papa.", "Tata."));
        List<String> kinds = kinds(Lesson.of(course, 0, Pronunciation.ROMANIAN));
        assertEquals(Collections.singletonList("SOUND cinci"), kinds.subList(2, 3));
        assertEquals("MEANING Cinci.", kinds.get(3));
    }

    @Test public void theSameLessonAlwaysAsksTheSameSounds() {
        assertEquals(kinds(Lesson.of(ROMANIAN, 0, Pronunciation.ROMANIAN)),
                kinds(Lesson.of(ROMANIAN, 0, Pronunciation.ROMANIAN)));
    }
}
