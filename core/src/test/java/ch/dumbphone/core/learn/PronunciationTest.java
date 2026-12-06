package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class PronunciationTest {
    private static final Pronunciation RO = Pronunciation.ROMANIAN;

    private static String say(String text) {
        return RO.respell(text);
    }

    @Test public void onlyTheRomanianCourseHasAPronunciation() {
        assertSame(RO, Pronunciation.of("Roumain"));
        assertNull(Pronunciation.of("Anglais"));
        assertNull(Pronunciation.of("Espagnol"));
    }

    @Test public void theLettersWithMarksHaveTheirOwnSounds() {
        assertEquals("akasseu", say("acasă"));
        assertEquals("mîiné", say("mâine"));
        assertEquals("chi", say("și"));
        assertEquals("fatseu", say("față"));
    }

    @Test public void theOldLettersWithACedillaSoundLikeTheOnesWithAComma() {
        assertEquals(say("și față"), say("şi faţă"));
    }

    @Test public void cAndGAreSoftBeforeEAndIAndHardElsewhere() {
        assertEquals("tchiné", say("cine"));
        assertEquals("kopil", say("copil"));
        assertEquals("mérdjé", say("merge"));
        assertEquals("gata", say("gata"));
    }

    @Test public void anHAfterCOrGKeepsThemHard() {
        assertEquals("ok'", say("ochi"));
        assertEquals("guiatseu", say("gheață"));
    }

    @Test public void anIAfterASoftCOrGBeforeAnotherVowelIsNotSaid() {
        assertEquals("tchorbeu", say("ciorbă"));
        assertEquals("tchaï", say("ceai"));
    }

    @Test public void aFinalIAfterAConsonantIsBarelyBreathed() {
        assertEquals("tchinntch'", say("cinci"));
        assertEquals("ounnk'", say("unchi"));
        assertEquals("loup'", say("lupi"));
    }

    @Test public void aFinalIIsSaidInAWordOfOneSyllableOrAfterAVowel() {
        assertEquals("mi", say("mi"));
        assertEquals("kopii", say("copii"));
    }

    @Test public void vowelsAndPairsOfVowels() {
        assertEquals("nou", say("nu"));
        assertEquals("fwarté", say("foarte"));
        assertEquals("diminiatsa", say("dimineața"));
    }

    @Test public void anIAfterAOrOIsSaidApartNotLikeTheFrenchAiOrOi() {
        assertEquals("aïtch'", say("aici"));
        assertEquals("maï", say("mai"));
        assertEquals("noï", say("noi"));
        assertTrue(RO.wrongReadings("mai").contains("mai"));
    }

    @Test public void someShortWordsStartingWithEStartWithAY() {
        assertEquals("iésté", say("este"));
        assertEquals("iéou", say("eu"));
        assertEquals("ia", say("ea"));
        assertEquals("iécht'", say("ești"));
        assertEquals("épouizat", say("epuizat"));
    }

    @Test public void anSIsNeverAZAndAnNOrMIsNeverNasal() {
        assertEquals("kassa", say("casa"));
        assertEquals("ass", say("as"));
        assertEquals("sounnt", say("sunt"));
        assertEquals("înntsélég", say("înțeleg"));
        assertEquals("biné", say("bine"));
    }

    @Test public void aSentenceKeepsItsSpacesAndPunctuationAndLosesItsCapitals() {
        assertEquals("nou înntsélég.", say("Nu înțeleg."));
        assertEquals("mi-ié frikeu!", say("Mi-e frică!"));
    }

    // --- what a French reader would wrongly say

    @Test public void aWrongReadingKeepsOneRuleAsAFrenchReaderWouldSayIt() {
        List<String> wrong = RO.wrongReadings("cinci");
        assertTrue(wrong.contains("sinntch'"));
        assertTrue(wrong.contains("tchinntchi"));
        assertFalse(wrong.contains(say("cinci")));
    }

    @Test public void theWrongReadingsAreDifferentFromEachOther() {
        List<String> wrong = RO.wrongReadings("ceașcă");
        assertEquals(wrong.size(), new java.util.HashSet<>(wrong).size());
        assertTrue(wrong.size() >= 2);
    }

    @Test public void aWordReadLikeInFrenchHasNoWrongReading() {
        assertTrue(RO.wrongReadings("tata").isEmpty());
    }

    // --- the guide

    @Test public void theGuideShowsEachRuleWithAnExampleAndHowToSayIt() {
        assertTrue(RO.guide.size() >= 12);
        for (Pronunciation.Sound sound : RO.guide) {
            assertFalse(sound.letters.isEmpty());
            assertFalse(sound.how.isEmpty());
            assertFalse(sound.example.isEmpty());
            assertEquals(say(sound.example), sound.said);
        }
    }

    @Test public void theGuideStartsWithTheLettersWithMarks() {
        List<String> first = Arrays.asList(RO.guide.get(0).letters, RO.guide.get(1).letters,
                RO.guide.get(2).letters, RO.guide.get(3).letters);
        assertEquals(Arrays.asList("ă", "â  î", "ș", "ț"), first);
    }
}
