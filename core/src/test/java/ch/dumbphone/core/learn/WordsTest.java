package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class WordsTest {
    @Test public void punctuationAroundAWordIsDropped() {
        assertEquals(Arrays.asList("Hello", "world"), Words.of("Hello, world!"));
        assertEquals(Arrays.asList("Wait", "what"), Words.of("(Wait...) what?!"));
        assertEquals(Arrays.asList("Oui"), Words.of("Oui…"));
    }

    @Test public void frenchGuillemetsAndSpanishOpeningMarksAreDropped() {
        assertEquals(Arrays.asList("Bonjour", "dit-il"), Words.of("« Bonjour », dit-il."));
        assertEquals(Arrays.asList("Bonjour"), Words.of("«Bonjour»"));
        assertEquals(Arrays.asList("Qué", "tal"), Words.of("¿Qué tal?"));
        assertEquals(Arrays.asList("Hola"), Words.of("¡Hola!"));
        assertEquals(Arrays.asList("Yes", "no"), Words.of("“Yes” ‘no’"));
    }

    @Test public void anApostropheOrAHyphenInsideAWordStays() {
        assertEquals(Arrays.asList("l'eau", "est-ce", "aujourd’hui"), Words.of("l'eau, est-ce aujourd’hui ?"));
    }

    @Test public void severalSpacesSeparateLikeOne() {
        assertEquals(Arrays.asList("a", "b", "c"), Words.of("  a   b \t c  "));
    }

    @Test public void anEmptySentenceOrOnlyPunctuationGivesNoWord() {
        assertTrue(Words.of("").isEmpty());
        assertTrue(Words.of("   ").isEmpty());
        assertTrue(Words.of("?! ... »").isEmpty());
    }

    @Test public void plainKeepsTheSpaceAfterAOneLetterWord() {
        assertEquals("a b", Words.plain("A b"));
    }

    @Test public void plainLowercasesKeepsAccentsAndPutsOneSpaceBetweenWords() {
        assertEquals("été à paris", Words.plain("  Été,   À PARIS ! "));
        assertEquals("qué tal", Words.plain("¿Qué tal?"));
        assertEquals("", Words.plain("..."));
    }
}
