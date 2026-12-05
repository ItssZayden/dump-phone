package ch.dumbphone.core.dict;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class DictionaryTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File cache() throws IOException {
        File cache = new File(tmp.getRoot(), "cache");
        cache.mkdirs();
        return cache;
    }

    private StarDict open(StarDictFixture fixture) throws IOException {
        return StarDict.open(fixture.writeTo(tmp.newFolder()), cache());
    }

    private static String only(List<Definition> found) {
        assertEquals(1, found.size());
        return found.get(0).html;
    }

    private static String numbered(int i) {
        return String.format("mot%03d", i);
    }

    /** "mot000", "mot001"… each with "définition" and its number: the word numbered i is the record i. */
    private static StarDictFixture numberedWords(int count) {
        StarDictFixture fixture = new StarDictFixture();
        for (int i = 0; i < count; i++) fixture.word(numbered(i), "définition " + i);
        return fixture;
    }

    /** Each word defined as itself and "!", to see which entry a lookup reached. */
    private static StarDictFixture defining(StarDictFixture fixture, String... words) {
        for (String word : words) fixture.word(word, word + "!");
        return fixture;
    }

    /** {@code count} words made of {@code prefix} and two digits, to push the next ones further in the list. */
    private static StarDictFixture filling(StarDictFixture fixture, String prefix, int count) {
        for (int i = 0; i < count; i++) fixture.word(String.format("%s%02d", prefix, i), "…");
        return fixture;
    }

    private static void assertBroken(StarDict dict, String word) {
        try {
            dict.lookup(word);
            fail("looking up " + word + " should have said the dictionary is broken");
        } catch (IOException expected) {
            // what the caller is told
        }
    }

    // --- the definitions file

    @Test public void aDictzipIsReadAcrossItsChunks() throws IOException {
        byte[] text = StarDictFixture.utf8("Le chien des Baskerville, un roman d’Arthur Conan Doyle.");
        File dz = tmp.newFile("a.dict.dz");
        StarDictFixture.write(dz, StarDictFixture.dictzip(text, 10));
        assertArrayEquals(Arrays.copyOfRange(text, 7, 33), DictData.open(dz).read(7, 26));
        assertArrayEquals(Arrays.copyOfRange(text, 0, 10), DictData.open(dz).read(0, 10));
        assertArrayEquals(Arrays.copyOfRange(text, 50, text.length), DictData.open(dz).read(50, text.length - 50));
    }

    private File dictzip(String text, int chunk, String fileName) throws IOException {
        File dz = tmp.newFile(fileName + chunk + ".dict.dz");
        StarDictFixture.write(dz, StarDictFixture.dictzip(StarDictFixture.utf8(text), chunk, fileName));
        return dz;
    }

    @Test public void aDefinitionEndingWithTheLastFullChunkIsRead() throws IOException {
        File dz = dictzip("abcdefghijklmnopqrst", 10, "test.dict");
        assertArrayEquals(StarDictFixture.utf8("klmnopqrst"), DictData.open(dz).read(10, 10));
        assertArrayEquals(StarDictFixture.utf8("pqrst"), DictData.open(dz).read(15, 5));
    }

    @Test(expected = IOException.class) public void aDefinitionLongerThanTheLastChunkIsRefused() throws IOException {
        DictData.open(dictzip("abcdefghijklmnopqrstuvwxy", 10, "test.dict")).read(22, 8);
    }

    @Test(expected = IOException.class) public void aDefinitionPastTheLastChunkIsRefused() throws IOException {
        DictData.open(dictzip("abcdefghijklmnopqrst", 10, "test.dict")).read(20, 1);
    }

    @Test public void theHeaderMayHaveNoFileNameOrOneThatLooksLikeAChunkList() throws IOException {
        byte[] text = StarDictFixture.utf8("abcdefghijklmnopqrstuvwxy");
        assertArrayEquals(text, DictData.open(dictzip("abcdefghijklmnopqrstuvwxy", 10, null)).read(0, 25));
        assertArrayEquals(text, DictData.open(dictzip("abcdefghijklmnopqrstuvwxy", 10, "RAaaaaaaaaaa.dict")).read(0, 25));
    }

    private String refusal(int at, int value) throws IOException {
        byte[] bytes = StarDictFixture.dictzip(StarDictFixture.utf8("abcdefghij"), 10);
        bytes[at] = (byte) value;
        File dz = new File(tmp.getRoot(), "bad" + at + ".dict.dz");
        StarDictFixture.write(dz, bytes);
        try {
            DictData.open(dz).read(0, 10);
            return "read";
        } catch (IOException refused) {
            return refused.getMessage();
        }
    }

    @Test public void aFileThatIsNotGzipOrHasNoExtraFieldIsNoDictzip() throws IOException {
        assertEquals("not a dictzip file", refusal(0, 0x1e));
        assertEquals("not a dictzip file", refusal(1, 0x8a));
        assertEquals("not a dictzip file", refusal(3, 8));
    }

    @Test public void aPlainDictIsReadAsIs() throws IOException {
        File plain = tmp.newFile("a.dict");
        StarDictFixture.write(plain, StarDictFixture.utf8("abcdefghij"));
        assertArrayEquals(StarDictFixture.utf8("cdef"), DictData.open(plain).read(2, 4));
    }

    // --- looking a word up

    @Test public void aWordGivesItsDefinitionAndTheDictionarysName() throws IOException {
        StarDict dict = open(new StarDictFixture().named("Académie", "fr-fr")
                .word("chien", "<b>chien</b> n. m.").word("chat", "félin").word("été", "saison"));
        List<Definition> found = dict.lookup("chien");
        assertEquals("<b>chien</b> n. m.", only(found));
        assertEquals("Académie", found.get(0).dictionary);
        assertEquals("chien", found.get(0).word);
        assertEquals("saison", only(dict.lookup("été")));
        assertEquals("Académie", dict.name);
    }

    @Test public void anInflectedFormLeadsToItsEntry() throws IOException {
        StarDict dict = open(new StarDictFixture().word("aller", "verbe").word("chien", "animal")
                .synonym("allait", "aller").synonym("chiens", "chien"));
        assertEquals("verbe", only(dict.lookup("allait")));
        assertEquals("animal", only(dict.lookup("chiens")));
    }

    @Test public void anEntryReachedTwiceIsShownOnce() throws IOException {
        StarDict dict = open(new StarDictFixture().word("chien", "animal").synonym("chien", "chien")
                .synonym("Chien", "chien"));
        assertEquals("animal", only(dict.lookup("chien")));
        assertEquals("animal", only(dict.lookup("Chien")));
    }

    @Test public void aWordWithACapitalIsAlsoLookedUpWithout() throws IOException {
        StarDict dict = open(new StarDictFixture().word("le", "article").word("Été", "nom propre")
                .word("été", "saison").word("Holmes", "détective"));
        assertEquals("article", only(dict.lookup("Le")));
        assertEquals("détective", only(dict.lookup("Holmes")));
        List<Definition> both = dict.lookup("Été");
        assertEquals(2, both.size());
        assertEquals("nom propre", both.get(0).html);
        assertEquals("saison", both.get(1).html);
        assertEquals("saison", only(dict.lookup("été")));
        assertEquals("saison", only(dict.lookup("ÉTÉ")));
    }

    @Test public void anElidedArticleOrPronounIsDropped() throws IOException {
        StarDict dict = open(new StarDictFixture().word("usure", "usage").word("il", "pronom")
                .word("aujourd'hui", "ce jour").word("homme", "humain"));
        assertEquals("usage", only(dict.lookup("l’usure")));
        assertEquals("pronom", only(dict.lookup("qu’il")));
        assertEquals("humain", only(dict.lookup("L'homme")));
        assertEquals("ce jour", only(dict.lookup("aujourd’hui")));
    }

    @Test public void softHyphensAndPunctuationAroundAWordAreDropped() throws IOException {
        StarDict dict = open(new StarDictFixture().word("chambre", "pièce").word("quelques-uns", "certains"));
        assertEquals("pièce", only(dict.lookup("cham­bre")));
        assertEquals("pièce", only(dict.lookup("’chambre-")));
        assertEquals("certains", only(dict.lookup("quelques-uns")));
    }

    @Test public void anUnknownWordGivesNothing() throws IOException {
        StarDict dict = open(new StarDictFixture().word("chien", "animal").synonym("chiens", "chien"));
        assertTrue(dict.lookup("loup").isEmpty());
        assertTrue(dict.lookup("chie").isEmpty());
        assertTrue(dict.lookup("chienne").isEmpty());
        assertTrue(dict.lookup("").isEmpty());
        assertTrue(dict.lookup("’-").isEmpty());
    }

    @Test public void everyWordOfALongListIsFound() throws IOException {
        StarDictFixture fixture = numberedWords(150);
        for (int i = 0; i < 150; i += 7) fixture.synonym(String.format("mots%03d", i), numbered(i));
        StarDict dict = open(fixture);
        for (int i = 0; i < 150; i++) assertEquals("définition " + i, only(dict.lookup(numbered(i))));
        for (int i = 0; i < 150; i += 7) assertEquals("définition " + i, only(dict.lookup(String.format("mots%03d", i))));
        assertTrue(dict.lookup("mot150").isEmpty());
        assertTrue(dict.lookup("a").isEmpty());
        assertTrue(dict.lookup("zzz").isEmpty());
    }

    @Test public void everyWordIsFoundWhereverThePagesOfTheIndexEnd() throws IOException {
        for (int count : new int[] {32, 33, 64, 65, 100}) {
            StarDict dict = open(numberedWords(count));
            for (int i = 0; i < count; i++) assertEquals("définition " + i, only(dict.lookup(numbered(i))));
            assertTrue(dict.lookup(numbered(count)).isEmpty());
            assertTrue(dict.lookup("a").isEmpty());
            assertTrue(dict.lookup("zzz").isEmpty());
        }
    }

    @Test public void aFormLeadsToAnEntryAtEitherEndOfAPageAlsoWithAKeptWordIndex() throws IOException {
        StarDictFixture fixture = numberedWords(65);
        int[] ends = {0, 31, 32, 63, 64};
        for (int i : ends) fixture.synonym("forme" + i, numbered(i));
        File folder = fixture.writeTo(tmp.newFolder());
        for (int opened = 0; opened < 2; opened++) {
            StarDict dict = StarDict.open(folder, cache());
            for (int i : ends) assertEquals("définition " + i, only(dict.lookup("forme" + i)));
        }
    }

    @Test public void aFormLeadingPastTheLastEntryOrBeforeTheFirstIsAnError() throws IOException {
        assertBroken(open(numberedWords(32).pointer("forme", 32)), "forme");
        assertBroken(open(numberedWords(33).pointer("forme", 33)), "forme");
        assertBroken(open(numberedWords(33).pointer("forme", 64)), "forme");
        assertBroken(open(numberedWords(33).pointer("forme", -1)), "forme");
        assertEquals("définition 32", only(open(numberedWords(33).pointer("forme", 32)).lookup("forme")));
    }

    @Test public void wordsDifferingOnlyByCaseAreFoundOnBothSidesOfAPageEnd() throws IOException {
        StarDict dict = open(defining(filling(new StarDictFixture(), "a", 31), "Mot", "mot", "n"));
        List<Definition> both = dict.lookup("Mot");
        assertEquals(2, both.size());
        assertEquals("Mot!", both.get(0).html);
        assertEquals("mot!", both.get(1).html);
        assertEquals("mot!", only(dict.lookup("mot")));
    }

    @Test public void aWordIsFoundJustBeforeAPageStartingWithACapitalOrANearbyLetter() throws IOException {
        StarDictFixture fixture = defining(filling(new StarDictFixture(), "a", 31), "ab", "Ad");
        defining(filling(fixture, "ae", 30), "az", "ba");
        defining(filling(fixture, "c", 30), "za", "Zb", "zc");
        StarDict dict = open(fixture);
        for (String word : new String[] {"ab", "Ad", "az", "ba", "za", "Zb", "zc"}) {
            assertEquals(word + "!", only(dict.lookup(word)));
        }
    }

    @Test public void aRecordCutShortIsAnError() throws IOException {
        assertBroken(open(defining(new StarDictFixture(), "chat", "chien").cutShortBy(1)), "chien");
        assertBroken(open(defining(new StarDictFixture(), "chat", "chien").cutShortBy(11)), "chat");
        assertBroken(open(defining(new StarDictFixture(), "a").cutShortBy(9)), "a");
    }

    @Test public void aWordIsStillFoundWhenTheListIsCutShortInALaterPage() throws IOException {
        StarDictFixture fixture = defining(filling(new StarDictFixture(), "b", 30), "a", "b", "c");
        assertEquals("a!", only(open(fixture.cutShortBy(1)).lookup("a")));
    }

    @Test public void aListOfMoreThanAThousandPagesIsRead() throws IOException {
        StarDictFixture fixture = new StarDictFixture().plain();
        int count = 1024 * WordList.PAGE + 1;
        for (int i = 0; i < count; i++) fixture.word(String.format("%05d", i), "d" + i);
        StarDict dict = open(fixture);
        assertEquals("d0", only(dict.lookup("00000")));
        assertEquals("d" + (count - 1), only(dict.lookup(String.format("%05d", count - 1))));
    }

    @Test public void sixtyFourBitOffsetsAndPlainDictsAreRead() throws IOException {
        StarDict dict = open(new StarDictFixture().wideOffsets().plain().word("chien", "animal").word("chat", "félin"));
        assertEquals("félin", only(dict.lookup("chat")));
        assertEquals("animal", only(dict.lookup("chien")));
    }

    @Test public void theWordIndexIsKeptAndAStaleOneIsRebuilt() throws IOException {
        File folder = new StarDictFixture().word("chien", "animal").writeTo(tmp.newFolder());
        File cache = cache();
        assertEquals("animal", only(StarDict.open(folder, cache).lookup("chien")));
        File[] kept = cache.listFiles();
        assertEquals(1, kept.length);
        StarDictFixture.write(kept[0], new byte[] {1, 2, 3});
        assertEquals("animal", only(StarDict.open(folder, cache).lookup("chien")));
        new StarDictFixture().word("chat", "félin").word("chien", "canidé").writeTo(folder);
        assertEquals("canidé", only(StarDict.open(folder, cache).lookup("chien")));
    }

    @Test public void aKeptWordIndexIsReadNotRebuilt() throws IOException {
        File folder = new StarDictFixture().word("chat", "félin").word("chien", "animal").writeTo(tmp.newFolder());
        File cache = cache();
        StarDict.open(folder, cache).lookup("chien");
        File kept = cache.listFiles()[0];
        assertTrue(kept.setLastModified(1_000_000_000_000L));
        assertEquals("félin", only(StarDict.open(folder, cache).lookup("chat")));
        assertEquals(1_000_000_000_000L, kept.lastModified());
    }

    @Test public void aKeptWordIndexOfAnotherKindOrLengthIsRebuilt() throws IOException {
        File folder = new StarDictFixture().word("chien", "animal").writeTo(tmp.newFolder());
        File cache = cache();
        StarDict.open(folder, cache).lookup("chien");
        File kept = cache.listFiles()[0];
        byte[] good = Files.readAllBytes(kept.toPath());
        byte[] otherKind = good.clone();
        otherKind[0] ^= 1;
        byte[] otherLength = good.clone();
        otherLength[7] ^= 1;
        for (byte[] wrong : new byte[][] {otherKind, otherLength}) {
            StarDictFixture.write(kept, wrong);
            assertEquals("animal", only(StarDict.open(folder, cache).lookup("chien")));
            assertArrayEquals(good, Files.readAllBytes(kept.toPath()));
        }
    }

    @Test public void aFolderWithoutDictionaryIsNone() throws IOException {
        assertNull(StarDict.open(tmp.newFolder(), cache()));
    }

    @Test public void aMissingFolderIsNoDictionary() throws IOException {
        assertNull(StarDict.open(new File(tmp.getRoot(), "absent"), cache()));
    }

    // --- several dictionaries

    @Test public void monolingualDictionariesComeFirstThenByNameWhateverTheCase() throws IOException {
        File root = tmp.newFolder("Dictionnaires");
        new StarDictFixture().named("Alpha", "fr-en").word("chien", "dog").writeTo(new File(root, "a"));
        new StarDictFixture().named("Zed", "fr-fr").word("chien", "canidé").writeTo(new File(root, "c"));
        new StarDictFixture().named("beta", "FR-fr").word("chien", "animal").writeTo(new File(root, "b"));
        new StarDictFixture().named("Gamma", "en-fr").word("chien", "hound").writeTo(new File(root, "d"));
        new File(root, "vide").mkdirs();
        List<StarDict> all = Dictionaries.open(root, cache());
        assertEquals(4, all.size());
        List<Definition> found = Dictionaries.lookup(all, "chien");
        assertEquals(Arrays.asList("beta", "Zed", "Alpha", "Gamma"),
                Arrays.asList(found.get(0).dictionary, found.get(1).dictionary, found.get(2).dictionary, found.get(3).dictionary));
        assertEquals("animal", found.get(0).html);
    }

    @Test public void aDictionaryIsMonolingualWhenBothItsLanguagesAreTheSame() {
        assertTrue(Dictionaries.monolingual("fr-fr"));
        assertTrue(Dictionaries.monolingual("FR-fr"));
        assertEquals(false, Dictionaries.monolingual("fr-en"));
        assertEquals(false, Dictionaries.monolingual("fr"));
        assertEquals(false, Dictionaries.monolingual("fr-fr-fr"));
        assertEquals(false, Dictionaries.monolingual(""));
    }

    @Test public void aMissingFolderOrABrokenDictionaryGivesWhatTheOthersKnow() throws IOException {
        assertTrue(Dictionaries.open(new File(tmp.getRoot(), "absent"), cache()).isEmpty());
        File root = tmp.newFolder("Dictionnaires");
        new StarDictFixture().named("Bon", "fr-fr").word("chien", "animal").writeTo(new File(root, "a"));
        File broken = new StarDictFixture().named("Cassé", "fr-fr").word("chien", "canidé").writeTo(new File(root, "b"));
        List<StarDict> all = Dictionaries.open(root, cache());
        StarDictFixture.write(new File(broken, "test.dict.dz"), new byte[20]);
        assertEquals("animal", only(Dictionaries.lookup(all, "chien")));
    }

    // --- the window

    @Test public void theWindowNamesEachDictionaryAboveItsEntry() {
        List<Definition> found = Arrays.asList(new Definition("A & B", "chien", "<i>animal</i>"),
                new Definition("C", "chien", "dog"));
        assertEquals("<b>A &amp; B</b><br><i>animal</i><br><br><b>C</b><br>dog", DictionaryPage.html(found, 2));
    }

    @Test public void theWindowSaysWhyThereIsNothing() {
        List<Definition> none = Arrays.asList();
        assertEquals("Aucun dictionnaire ne connaît ce mot.", DictionaryPage.html(none, 3));
        assertEquals("Pas de dictionnaire : copie-les (format StarDict) dans le dossier Dictionnaires.",
                DictionaryPage.html(none, 0));
    }

    @Test public void listsBecomeNumberedOrDottedLines() {
        String html = "<p>Nom</p><ol><li>un</li><li class=\"x\">deux<ul><li>a</li></ul></li><li>trois</li></OL>fin";
        assertEquals("<b>D</b><br><p>Nom</p><br>1. un<br>2. deux<br>• a<br><br>3. trois<br>fin",
                DictionaryPage.html(Arrays.asList(new Definition("D", "mot", html)), 1));
    }
}
