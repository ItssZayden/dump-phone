package ch.dumbphone.core.dict;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ch.dumbphone.core.learn.Card;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class NewWordTest {
    private static Definition def(String html) {
        return new Definition("Académie", "baie", html);
    }

    // --- the card: the word, and the first definition as plain text

    @Test public void theCardIsTheWordAndItsFirstDefinitionWithoutMarkup() {
        Card card = NewWord.card(" baie ", Arrays.asList(
                def("<b>BAIE</b> n. f.<br>Petit  golfe&nbsp;; <i>la baie d&#39;Along</i> &amp; autres."),
                def("Fruit.")));
        assertEquals("baie", card.front);
        assertEquals("BAIE n. f. Petit golfe ; la baie d'Along & autres.", card.back);
    }

    @Test public void entitiesAreReadAsTheirLetters() {
        assertEquals("< > \" é", NewWord.plain("&lt; &gt; &quot; &#233;"));
        assertEquals("& rien;", NewWord.plain("& rien;"));
        assertEquals("a", NewWord.plain("<p>a</p"));
        assertEquals("TRÉSOR. n. m., or", NewWord.plain("<b>TRÉSOR</b>. n. m.<i>, or</i>"));
        assertEquals("A ' x", NewWord.plain("&#x41; &apos; x&#9999999;"));
        assertEquals("&eacute;", NewWord.plain("&eacute;"));
    }

    @Test public void aLongDefinitionIsCutAtAWord() {
        StringBuilder long_ = new StringBuilder();
        for (int i = 0; i < 100; i++) long_.append("mot ");
        String back = NewWord.card("x", Collections.singletonList(def(long_.toString()))).back;
        assertTrue(back.endsWith("mot …"));
        assertTrue(back.length() <= NewWord.MOST + 2);
        String exact = long_.substring(0, NewWord.MOST);
        assertEquals(exact.trim(), NewWord.card("x", Collections.singletonList(def(exact))).back);
        String full = new String(new char[NewWord.MOST]).replace('\0', 'a');
        assertEquals(full, NewWord.card("x", Collections.singletonList(def(full))).back);
        String b = new String(new char[NewWord.MOST]).replace('\0', 'b');
        assertEquals("a …", NewWord.card("x", Collections.singletonList(def("a " + b))).back);
        String unbroken = new String(new char[NewWord.MOST + 5]).replace('\0', 'a');
        assertEquals(NewWord.MOST + 2, NewWord.card("x", Collections.singletonList(def(unbroken))).back.length());
    }

    @Test public void noDefinitionMakesNoCard() {
        assertNull(NewWord.card("baie", Collections.<Definition>emptyList()));
        assertNull(NewWord.card("baie", Collections.singletonList(def("<br> "))));
        assertNull(NewWord.card(" ", Collections.singletonList(def("Petit golfe"))));
    }

    // --- the deck

    @Test public void aWordAlreadyInTheDeckIsKnownWhateverItsCase() {
        List<Card> deck = new ArrayList<>(Collections.singletonList(new Card("Baie", "golfe")));
        assertTrue(NewWord.known(deck, "baie"));
        assertFalse(NewWord.known(deck, "golfe"));
    }

    @Test public void theCardGoesAtTheEndOfTheDeckOnALineOfItsOwn() {
        Card baie = new Card("baie", "Petit golfe");
        String tab = String.valueOf((char) 9), nl = String.valueOf((char) 10);
        assertEquals("baie" + tab + "Petit golfe" + nl, NewWord.withCard("", baie));
        assertEquals("a;b" + nl + "baie" + tab + "Petit golfe" + nl, NewWord.withCard("a;b", baie));
        assertEquals("a;b" + nl + "baie" + tab + "Petit golfe" + nl, NewWord.withCard("a;b" + nl, baie));
        assertNull(NewWord.withCard("Baie;golfe" + nl, baie));
    }

    @Test public void theVocabularyDeckIsOfferedFirstWhenItIsNotThereYet() {
        assertEquals(Arrays.asList("Vocabulaire", "Anglais"), NewWord.decks(Collections.singletonList("Anglais")));
        assertEquals(Arrays.asList("Anglais", "Vocabulaire"), NewWord.decks(Arrays.asList("Anglais", "Vocabulaire")));
        assertEquals(Collections.singletonList("Vocabulaire"), NewWord.decks(Collections.<String>emptyList()));
    }

    // --- Wikipédia

    @Test public void theSummaryOfAPageIsAskedByItsTitle() {
        assertEquals("https://fr.wikipedia.org/api/rest_v1/page/summary/Baie_d%27Along",
                Wikipedia.summaryUrl(" Baie d'Along "));
        assertEquals("https://fr.wikipedia.org/api/rest_v1/page/summary/%C3%A9t%C3%A9", Wikipedia.summaryUrl("été"));
    }

    @Test public void theSummaryShowsItsSource() {
        assertEquals("Une baie est un golfe.\n\nSource : Wikipédia (CC BY-SA)", Wikipedia.text(" Une baie est un golfe. "));
        assertEquals("Wikipédia n'a pas de page pour ce mot.", Wikipedia.text(""));
        assertEquals("Wikipédia n'a pas de page pour ce mot.", Wikipedia.text(null));
    }
}
