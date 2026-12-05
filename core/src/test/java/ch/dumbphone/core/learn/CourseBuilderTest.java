package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class CourseBuilderTest {
    private static final int ALL = 1000;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** What a list of pairs says, one "french=target" per pair. */
    private static List<String> told(List<Card> pairs) {
        List<String> told = new ArrayList<>();
        for (Card pair : pairs) told.add(pair.front + "=" + pair.back);
        return told;
    }

    // --- reading the corpus

    @Test public void theTwoTextsArePairedLineByLineFrenchInFront() {
        List<Card> pairs = CourseBuilder.pairs("el gato\nel perro\n", "le chat\nle chien\n");
        assertEquals(Arrays.asList("le chat=el gato", "le chien=el perro"), told(pairs));
    }

    @Test public void linesBeyondTheShorterTextAreIgnored() {
        assertEquals(Arrays.asList("un=uno"), told(CourseBuilder.pairs("uno\ndos\ntres", "un")));
        assertEquals(Arrays.asList("un=uno"), told(CourseBuilder.pairs("uno", "un\ndeux")));
    }

    @Test public void aPairWithABlankSideIsIgnoredAndTheLinesStayAligned() {
        List<Card> pairs = CourseBuilder.pairs("uno\n\ntres\n  \ncinco", "un\ndeux\n\nquatre\ncinq");
        assertEquals(Arrays.asList("un=uno", "cinq=cinco"), told(pairs));
    }

    @Test public void windowsLineEndsAndSpacesAroundALineAreDropped() {
        assertEquals(Arrays.asList("un=uno", "deux=dos"), told(CourseBuilder.pairs(" uno \r\ndos\r\n", "un\r\n deux")));
    }

    @Test public void emptyTextsGiveNoPair() {
        assertEquals(Collections.emptyList(), told(CourseBuilder.pairs("", "")));
    }

    // --- which pairs are kept

    private static Card pair(String french, String target) {
        return new Card(french, target);
    }

    private static List<String> course(Card... corpus) {
        return told(CourseBuilder.build(Arrays.asList(corpus), ALL));
    }

    private static List<String> targets(int max, String... targets) {
        List<Card> corpus = new ArrayList<>();
        for (String target : targets) corpus.add(pair("fr " + letters(corpus.size() + 1), target));
        List<String> taken = new ArrayList<>();
        for (Card card : CourseBuilder.build(corpus, max)) taken.add(card.back);
        return taken;
    }

    private static boolean kept(String french, String target) {
        return course(pair(french, target)).size() == 1;
    }

    private static String repeated(String word, int times) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < times; i++) text.append(i > 0 ? " " : "").append(word);
        return text.toString();
    }

    private static String letters(int count) {
        return repeated("a", count).replace(" ", "");
    }

    @Test public void theTargetHasTwoToSixWords() {
        assertFalse(kept("la", "la"));
        assertTrue(kept("la la", "la la"));
        assertTrue(kept("la la", "¡La, la la la la la!"));
        assertFalse(kept("la la", repeated("la", 7)));
    }

    @Test public void theFrenchHasOneToEightWords() {
        assertFalse(kept("...", "la la"));
        assertTrue(kept("Oui.", "la la"));
        assertTrue(kept(repeated("oui", 8), "la la"));
        assertFalse(kept(repeated("oui", 9), "la la"));
    }

    @Test public void eachSideHasAtMostSixtyCharacters() {
        assertTrue(kept("oui", letters(29) + " " + letters(30)));
        assertFalse(kept("oui", letters(30) + " " + letters(30)));
        assertTrue(kept(letters(60), "la la"));
        assertFalse(kept(letters(61), "la la"));
    }

    @Test public void aPairWithADigitATabOrADoubleQuoteIsDropped() {
        assertFalse(kept("oui", "la la 2"));
        assertFalse(kept("j'ai 2 chats", "la la"));
        assertFalse(kept("oui", "la\tla"));
        assertFalse(kept("oui\tnon", "la la"));
        assertFalse(kept("oui", "la \"la\""));
        assertFalse(kept("il dit \"oui\"", "la la"));
        assertTrue(kept("l'eau, « oui » !", "¿la la?"));
    }

    @Test public void onlyTheFirstPairOfATargetIsKeptWhateverItsCaseAndPunctuation() {
        assertEquals(Arrays.asList("Salut=la la"), course(pair("Salut", "la la"), pair("Bonjour", "¡La  la!")));
    }

    @Test public void onlyTheFirstPairOfAFrenchSentenceIsKept() {
        assertEquals(Arrays.asList("Oui=la la"), course(pair("Oui", "la la"), pair("oui !", "lo lo")));
    }

    @Test public void aDroppedPairDoesNotHideTheNextOneThatSaysTheSame() {
        assertEquals(Arrays.asList("Salut=la la"), course(pair("Salut 2", "la la"), pair("Salut", "la la")));
        assertEquals(Arrays.asList("Oui=la la", "non=la lo"),
                course(pair("Oui", "la la"), pair("Non", "La la."), pair("non", "la lo")));
    }

    // --- the learning order

    @Test public void sentencesOfCommonWordsComeFirstThenShortOnesThenByAlphabet() {
        assertEquals(Arrays.asList("el gato", "el perro", "un gato", "el gato come"),
                targets(ALL, "el gato come", "un gato", "el perro", "el gato"));
    }

    @Test public void aSentenceOfWordsSeenTwiceComesBeforeOneOfWordsSeenOnce() {
        assertEquals(Arrays.asList("yy zz", "zz yy"), targets(ALL, "aa bb", "zz yy", "yy zz"));
    }

    @Test public void aSentenceWithTwoNewWordsWaitsForAPassWhereOneOfThemIsKnown() {
        assertEquals(Arrays.asList("aa aa", "nn aa", "mm nn"), targets(ALL, "mm xx yy", "mm nn", "nn aa", "aa aa"));
    }

    @Test public void aSentenceWithoutNewWordIsTakenToo() {
        assertEquals(Arrays.asList("aa bb", "bb aa"), targets(ALL, "bb aa", "aa bb"));
    }

    @Test public void theFirstSentenceMayBringTwoNewWordsButNotThree() {
        assertEquals(Arrays.asList("la casa"), targets(ALL, "la casa"));
        assertEquals(Collections.emptyList(), targets(ALL, "la casa azul"));
    }

    @Test public void onceAWordIsKnownTwoNewWordsAreTooMany() {
        assertEquals(Arrays.asList("la casa"), targets(ALL, "zona azul", "la casa"));
    }

    @Test public void aPassThatTakesNothingEndsTheCourse() {
        assertEquals(Arrays.asList("aa aa", "aa bb"), targets(ALL, "aa aa", "cc dd ee", "aa bb", "ff gg"));
    }

    @Test public void theCourseStopsAtItsMaximum() {
        assertEquals(Arrays.asList("el gato", "el perro"), targets(2, "el gato come", "un gato", "el perro", "el gato"));
        assertEquals(Arrays.asList("el gato"), targets(1, "el gato come", "un gato", "el perro", "el gato"));
        assertEquals(Collections.emptyList(), targets(0, "el gato"));
    }

    // --- the program run on the PC

    private File file(String name, String text) throws IOException {
        File file = new File(tmp.getRoot(), name);
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
        return file;
    }

    @Test public void theProgramWritesTheCourseOfTheTwoTextsAsADeck() throws IOException {
        File target = file("es.txt", "el gato\nun gato\nel perro grande y gordo\n");
        File french = file("fr.txt", "le chat\nun chat\nle gros chien\n");
        File deck = new File(tmp.getRoot(), "Espagnol.tsv");
        CourseBuilder.main(new String[] {target.getPath(), french.getPath(), deck.getPath(), "10"});
        assertEquals("le chat\tel gato\nun chat\tun gato\n",
                new String(Files.readAllBytes(deck.toPath()), StandardCharsets.UTF_8));
    }

    @Test public void theProgramReadsALongTextWhole() throws IOException {
        StringBuilder targets = new StringBuilder();
        StringBuilder french = new StringBuilder();
        for (int i = 0; i < 9000; i++) {
            targets.append("aa ").append(letters(1 + i % 7)).append('\n');
            french.append("fr").append('\n');
        }
        targets.append("aa zz\n");
        french.append("gnou\n");
        File deck = new File(tmp.getRoot(), "long.tsv");
        CourseBuilder.main(new String[] {file("t.txt", targets.toString()).getPath(),
                file("f.txt", french.toString()).getPath(), deck.getPath(), "10"});
        assertEquals("fr\taa a\ngnou\taa zz\n",
                new String(Files.readAllBytes(deck.toPath()), StandardCharsets.UTF_8));
    }

    @Test public void anEmptyCorpusGivesAnEmptyCourse() {
        assertEquals(Collections.emptyList(), targets(ALL));
    }
}
