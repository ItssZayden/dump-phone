package ch.dumbphone.core.shelf;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class ShelfTest {
    private static final ShelfItem CHIEN = new ShelfItem("chien.epub", "Le Chien des Baskerville", "Arthur Conan Doyle", "Policiers", 0.4);
    private static final ShelfItem HOLMES = new ShelfItem("holmes.epub", "Les Aventures de Sherlock Holmes", "arthur conan doyle", "Policiers", 0.0);
    private static final ShelfItem ESSAIS = new ShelfItem("essais.epub", "Essais", "Michel de Montaigne", "", 1.0);
    private static final ShelfItem EMILE = new ShelfItem("emile.epub", "Émile", "Jean-Jacques Rousseau", "Philosophie", 0.2);
    private static final ShelfItem GIT = new ShelfItem("git.pdf", "Pro Git (fr)", "", "", 0.02);
    private static final List<ShelfItem> ALL = Arrays.asList(CHIEN, HOLMES, ESSAIS, EMILE, GIT);

    private static List<String> labels(List<ShelfGroup> groups) {
        List<String> labels = new ArrayList<>();
        for (ShelfGroup g : groups) labels.add(g.label + " " + keys(g.items));
        return labels;
    }

    private static List<String> keys(List<ShelfItem> items) {
        List<String> keys = new ArrayList<>();
        for (ShelfItem i : items) keys.add(i.key);
        return keys;
    }

    private static final List<ShelfItem> NONE = Collections.emptyList();

    // --- state

    @Test public void aBookIsNotStartedBeingReadOrFinished() {
        assertEquals(ShelfState.NOT_STARTED, ShelfState.of(0.0));
        assertEquals(ShelfState.READING, ShelfState.of(0.001));
        assertEquals(ShelfState.READING, ShelfState.of(0.979));
        assertEquals(ShelfState.FINISHED, ShelfState.of(0.98));
        assertEquals(ShelfState.FINISHED, ShelfState.of(1.0));
    }

    // --- what is being read, on top

    @Test public void theBooksBeingReadComeFirstTheLastOpenedFirst() {
        List<String> recent = Arrays.asList("git.pdf", "essais.epub", "chien.epub");
        assertEquals(Arrays.asList("git.pdf", "chien.epub", "emile.epub"), keys(Shelving.current(ALL, recent, 3)));
    }

    @Test public void onlyTheFewLastOpenedAreOnTop() {
        List<String> recent = Arrays.asList("emile.epub", "chien.epub", "git.pdf");
        assertEquals(Arrays.asList("emile.epub", "chien.epub"), keys(Shelving.current(ALL, recent, 2)));
    }

    @Test public void aBookNeverOpenedHereButStartedElsewhereStillCounts() {
        assertEquals(Arrays.asList("emile.epub", "chien.epub", "git.pdf"), keys(Shelving.current(ALL, Collections.<String>emptyList(), 3)));
    }

    // --- groups

    @Test public void byStateTheGroupsGoFromReadingToFinishedWithoutEmptyOnes() {
        assertEquals(Arrays.asList(
                "En cours [emile.epub, chien.epub, git.pdf]",
                "Pas commencés [holmes.epub]",
                "Terminés [essais.epub]"), labels(Shelving.groups(ALL, Grouping.STATE, NONE)));
        assertEquals(Collections.singletonList("Terminés [essais.epub]"),
                labels(Shelving.groups(Collections.singletonList(ESSAIS), Grouping.STATE, NONE)));
    }

    @Test public void byStateWhatIsOnTopIsNotListedAgain() {
        assertEquals(Arrays.asList(
                "En cours [git.pdf]",
                "Pas commencés [holmes.epub]",
                "Terminés [essais.epub]"), labels(Shelving.groups(ALL, Grouping.STATE, Arrays.asList(EMILE, CHIEN))));
        assertEquals(Arrays.asList(
                "Pas commencés [holmes.epub]",
                "Terminés [essais.epub]"), labels(Shelving.groups(ALL, Grouping.STATE, Arrays.asList(EMILE, CHIEN, GIT))));
    }

    @Test public void byAuthorCapitalsDoNotSplitAnAuthorAndTheUnknownComeLast() {
        assertEquals(Arrays.asList(
                "Arthur Conan Doyle [chien.epub, holmes.epub]",
                "Jean-Jacques Rousseau [emile.epub]",
                "Michel de Montaigne [essais.epub]",
                "Auteur inconnu [git.pdf]"), labels(Shelving.groups(ALL, Grouping.AUTHOR, Arrays.asList(EMILE, CHIEN))));
    }

    @Test public void byCollectionTheFoldersAreInOrderAndLooseBooksComeLast() {
        assertEquals(Arrays.asList(
                "Philosophie [emile.epub]",
                "Policiers [chien.epub, holmes.epub]",
                "Sans collection [essais.epub, git.pdf]"), labels(Shelving.groups(ALL, Grouping.COLLECTION, NONE)));
    }

    @Test public void titlesAreSortedWithoutMindingAccentsOrCapitals() {
        ShelfItem a = new ShelfItem("a", "étoile", "X", "", 0);
        ShelfItem b = new ShelfItem("b", "Zadig", "X", "", 0);
        ShelfItem c = new ShelfItem("c", "essais", "X", "", 0);
        assertEquals(Collections.singletonList("X [c, a, b]"), labels(Shelving.groups(Arrays.asList(b, a, c), Grouping.AUTHOR, NONE)));
    }

    @Test public void theGroupLineSaysHowManyBooksItHolds() {
        assertEquals("Policiers  ·  2", Shelving.groups(ALL, Grouping.COLLECTION, NONE).get(1).header());
    }

    @Test public void theGroupingChoiceIsKeptAsTextAndReadBack() {
        assertEquals(Grouping.AUTHOR, Grouping.decode(Grouping.AUTHOR.name()));
        assertEquals(Grouping.STATE, Grouping.decode(null));
        assertEquals(Grouping.STATE, Grouping.decode("autre"));
    }

    // --- the last opened

    @Test public void anOpenedBookGoesToTheFrontOfTheRecentOnes() {
        assertEquals(Arrays.asList("c", "a", "b"), Recent.push(Arrays.asList("a", "b", "c"), "c", 5));
        assertEquals(Arrays.asList("d", "a", "b"), Recent.push(Arrays.asList("a", "b", "c"), "d", 3));
        assertEquals(Collections.singletonList("a"), Recent.push(Collections.<String>emptyList(), "a", 3));
    }

    // --- collections from folders

    @Test public void aBookInASubfolderBelongsToThatCollection() {
        assertEquals("", Shelving.collection("/sdcard/Books", "/sdcard/Books/essais.epub"));
        assertEquals("Policiers", Shelving.collection("/sdcard/Books", "/sdcard/Books/Policiers/chien.epub"));
        assertEquals("Policiers / Doyle", Shelving.collection("/sdcard/Books", "/sdcard/Books/Policiers/Doyle/chien.epub"));
    }

    // --- a book as a short line

    @Test public void aShortLineSaysTheAuthorHowFarAndTheNote() {
        assertEquals("40 %", Shelving.percent(CHIEN));
        assertEquals("Arthur Conan Doyle  ·  40 %", Shelving.rowNote(CHIEN, "", Grouping.STATE));
        assertEquals("Arthur Conan Doyle  ·  40 %  ·  12 chapitres", Shelving.rowNote(CHIEN, "12 chapitres", Grouping.COLLECTION));
        assertEquals("2 %", Shelving.rowNote(GIT, "", Grouping.STATE));
        assertEquals("X  ·  50 %", Shelving.rowNote(new ShelfItem("x.epub", "T", "X", "", 0.5), "", Grouping.STATE));
    }

    @Test public void underItsAuthorABookDoesNotNameTheAuthorAgain() {
        assertEquals("40 %  ·  12 chapitres", Shelving.rowNote(CHIEN, "12 chapitres", Grouping.AUTHOR));
        assertEquals("40 %", Shelving.rowNote(CHIEN, "", Grouping.AUTHOR));
    }
}
