package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class DeckFilesTest {
    @Rule public TemporaryFolder dir = new TemporaryFolder();

    private static List<String> names(List<File> decks) {
        List<String> names = new ArrayList<>();
        for (File deck : decks) names.add(DeckFiles.name(deck));
        return names;
    }

    @Test public void theDecksAreTheTextFilesOfTheFolderInNaturalOrder() throws IOException {
        dir.newFile("Mots 10.tsv");
        dir.newFile("Mots 9.CSV");
        dir.newFile("notes.txt");
        dir.newFile("image.png");
        dir.newFile(".tsv");
        dir.newFolder("Dossier.tsv");
        List<String> expected = new ArrayList<>();
        expected.add("Mots 9");
        expected.add("Mots 10");
        expected.add("notes");
        assertEquals(expected, names(DeckFiles.in(dir.getRoot())));
        assertEquals(expected, DeckFiles.names(dir.getRoot()));
    }

    @Test public void aFolderThatIsNotThereHasNoDecks() {
        assertEquals(0, DeckFiles.in(new File(dir.getRoot(), "absent")).size());
    }

    @Test public void aDeckIsFoundByItsNameWhateverItsEndingElseItIsANewOne() throws IOException {
        File csv = dir.newFile("Anglais.csv");
        assertEquals(csv, DeckFiles.find(dir.getRoot(), "Anglais"));
        assertEquals(new File(dir.getRoot(), "Vocabulaire.tsv"), DeckFiles.find(dir.getRoot(), "Vocabulaire"));
    }

    @Test public void aNewDeckIsNamedWithoutWhatAFileNameCannotHold() {
        File deck = DeckFiles.named(dir.getRoot(), "  Mots/de\tla : liste? ");
        assertEquals("Mots de la liste.tsv", deck.getName());
        assertEquals(dir.getRoot(), deck.getParentFile());
    }
}
