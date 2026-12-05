package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class HighlightsTest {
    private static final List<Highlight> NONE = Collections.emptyList();

    // --- the list

    @Test public void highlightsRoundTripInReadingOrder() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(3, 0.5, "trois", 0, "une note"));
        list = Highlights.add(list, new Highlight(1, 0.2, "un", 1, ""));
        list = Highlights.add(list, new Highlight(3, 0.1, "deux", 0, ""));
        List<Highlight> read = Highlights.decode(Highlights.encode(list));
        assertEquals(3, read.size());
        assertEquals("un", read.get(0).text);
        assertEquals(1, read.get(0).nth);
        assertEquals("deux", read.get(1).text);
        assertEquals(3, read.get(2).chapter);
        assertEquals(0.5, read.get(2).fraction, 1e-9);
        assertEquals("une note", read.get(2).note);
    }

    @Test public void highlightingTheSameWordsAgainReplacesTheNote() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(2, 0.3, "mot", 1, "avant"));
        list = Highlights.add(list, new Highlight(2, 0.3, "mot", 1, "après"));
        assertEquals(1, list.size());
        assertEquals("après", list.get(0).note);
    }

    @Test public void theSameWordsElsewhereAreAnotherHighlight() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(2, 0.3, "mot", 0, ""));
        assertEquals(2, Highlights.add(list, new Highlight(2, 0.6, "mot", 1, "")).size());
        assertEquals(2, Highlights.add(list, new Highlight(3, 0.3, "mot", 0, "")).size());
        assertEquals(2, Highlights.add(list, new Highlight(2, 0.3, "mots", 0, "")).size());
    }

    @Test public void aNewNoteKeepsThePassage() {
        Highlight h = new Highlight(2, 0.3, "mot", 1, "avant").withNote("après");
        assertEquals(2, h.chapter);
        assertEquals(0.3, h.fraction, 1e-9);
        assertEquals("mot", h.text);
        assertEquals(1, h.nth);
        assertEquals("après", h.note);
    }

    @Test public void aHighlightCanBeRemoved() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(1, 0, "a", 0, ""));
        list = Highlights.add(list, new Highlight(2, 0, "b", 0, ""));
        List<Highlight> left = Highlights.remove(list, 0);
        assertEquals(1, left.size());
        assertEquals("b", left.get(0).text);
        assertEquals(2, list.size());
    }

    @Test public void onlyTheChaptersOwnHighlightsAreShownThere() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(1, 0, "a", 0, ""));
        list = Highlights.add(list, new Highlight(2, 0, "b", 0, ""));
        list = Highlights.add(list, new Highlight(2, 0.5, "c", 0, ""));
        List<Highlight> two = Highlights.inChapter(list, 2);
        assertEquals(2, two.size());
        assertEquals("c", two.get(1).text);
        assertTrue(Highlights.inChapter(list, 5).isEmpty());
    }

    @Test public void takenOverHighlightsJoinTheBooksOwnWithoutDoubles() {
        List<Highlight> mine = Highlights.add(NONE, new Highlight(2, 0.5, "mien", 0, ""));
        mine = Highlights.add(mine, new Highlight(1, 0, "deux fois", 0, "ma note"));
        List<Highlight> theirs = Highlights.add(NONE, new Highlight(1, 0, "deux fois", 0, ""));
        theirs = Highlights.add(theirs, new Highlight(0, 0, "à eux", 0, ""));
        List<Highlight> all = Highlights.addAll(mine, theirs);
        assertEquals(3, all.size());
        assertEquals("à eux", all.get(0).text);
        assertEquals("deux fois", all.get(1).text);
        assertEquals("ma note", all.get(1).note);
        assertEquals("mien", all.get(2).text);
    }

    @Test public void aHighlightsRankCountsOnlyItsChapter() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(1, 0.1, "a", 0, ""));
        list = Highlights.add(list, new Highlight(2, 0.1, "b", 0, ""));
        list = Highlights.add(list, new Highlight(2, 0.4, "c", 0, ""));
        list = Highlights.add(list, new Highlight(3, 0.2, "d", 0, ""));
        assertEquals(0, Highlights.rankInChapter(list, 0));
        assertEquals(0, Highlights.rankInChapter(list, 1));
        assertEquals(1, Highlights.rankInChapter(list, 2));
        assertEquals(0, Highlights.rankInChapter(list, 3));
        assertEquals(1, Highlights.rankInChapter(list.subList(1, 3), 1));
    }

    @Test public void thePageScriptGetsTheWordsAndTheirRankAsJson() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(1, 0.1, "il dit \"non\"", 2, "note"));
        list = Highlights.add(list, new Highlight(1, 0.5, "a\\b\u0001", 0, ""));
        assertEquals("[{\"t\":\"il dit \\\"non\\\"\",\"n\":2},{\"t\":\"a\\\\b\\u0001\",\"n\":0}]", Highlights.forPage(list));
        assertEquals("[]", Highlights.forPage(NONE));
    }

    @Test public void textAndNoteKeepNoTabOrNewLine() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(0, 0, "a\tb\nc", 0, "d\r\ne"));
        Highlight read = Highlights.decode(Highlights.encode(list)).get(0);
        assertEquals("a b c", read.text);
        assertEquals("d e", read.note);
    }

    @Test public void brokenLinesAreSkipped() {
        assertTrue(Highlights.decode(null).isEmpty());
        assertEquals(1, Highlights.decode("1:0.5\t0\tmot\t\nnot a highlight\n2:0.1\tx\tmot\t\n\n").size());
    }

    @Test public void anEmptyNoteSurvivesTheRoundTrip() {
        List<Highlight> list = Highlights.add(NONE, new Highlight(4, 0.25, "mot", 2, ""));
        assertEquals("", Highlights.decode(Highlights.encode(list)).get(0).note);
    }

    // --- KOReader's highlights

    private static final String SIDECAR = "return {\n"
            + "    [\"annotations\"] = {\n"
            + "        [1] = {\n"
            + "            [\"chapter\"] = \"Préface\",\n"
            + "            [\"color\"] = \"yellow\",\n"
            + "            [\"datetime\"] = \"2026-12-02 10:43:14\",\n"
            + "            [\"drawer\"] = \"lighten\",\n"
            + "            [\"page\"] = \"/body/DocFragment[3]/body/section/div[1]/p[4]/text()[5].3\",\n"
            + "            [\"pageno\"] = 5,\n"
            + "            [\"pos0\"] = \"/body/DocFragment[3]/body/section/div[1]/p[4]/text()[5].3\",\n"
            + "            [\"pos1\"] = \"/body/DocFragment[3]/body/section/div[1]/p[4]/text()[5].10\",\n"
            + "            [\"text\"] = \"exergue\",\n"
            + "        },\n"
            + "        [2] = {\n"
            + "            [\"chapter\"] = \"Un\",\n"
            + "            [\"note\"] = \"à revoir\\nplus tard\",\n"
            + "            [\"pos0\"] = \"/body/DocFragment[12]/body/p[2]/text().0\",\n"
            + "            [\"text\"] = \"il dit \\\"non\\\"\\\\oui\",\n"
            + "        },\n"
            + "        [3] = {\n"
            + "            [\"chapter\"] = \"Deux\",\n"
            + "            [\"page\"] = \"/body/DocFragment[13]/body/p[1]/text().0\",\n"
            + "            [\"text\"] = \"Signet sans surlignage\",\n"
            + "        },\n"
            + "    },\n"
            + "    [\"cache_file_path\"] = \"/x.cr3\",\n"
            + "    [\"percent_finished\"] = 0.36,\n"
            + "}\n";

    @Test public void koreaderHighlightsComeWithTheirChapterAndNote() {
        List<Highlight> found = KoreaderSidecar.highlights(SIDECAR);
        assertEquals(2, found.size());
        assertEquals(2, found.get(0).chapter);
        assertEquals("exergue", found.get(0).text);
        assertEquals(0, found.get(0).nth);
        assertEquals(0.0, found.get(0).fraction, 0.0);
        assertEquals(1, KoreaderSidecar.highlights(SIDECAR.substring(SIDECAR.indexOf("[\"annotations\"]"))).size() - 1);
        assertEquals("", found.get(0).note);
        assertEquals(11, found.get(1).chapter);
        assertEquals("il dit \"non\"\\oui", found.get(1).text);
        assertEquals("à revoir\nplus tard", found.get(1).note);
    }

    @Test public void aSidecarWithoutHighlightsGivesNone() {
        assertTrue(KoreaderSidecar.highlights(null).isEmpty());
        assertTrue(KoreaderSidecar.highlights("return {\n    [\"percent_finished\"] = 0.5,\n}\n").isEmpty());
        assertTrue(KoreaderSidecar.highlights("[\"annotations\"] = {\n},\n").isEmpty());
    }

    // --- export as a Markdown file

    private static final HighlightsExport.Chapters NAMES = new HighlightsExport.Chapters() {
        @Override public String name(int chapter) {
            return "Chapitre " + (chapter + 1);
        }
    };

    @Test public void theExportHasTheBookItsChaptersAndEachPassageWithItsNote() {
        List<Highlight> list = Arrays.asList(
                new Highlight(0, 0.1, "un mot", 0, ""),
                new Highlight(0, 0.5, "une phrase entière", 0, "à relire"),
                new Highlight(2, 0.2, "plus loin", 0, ""));
        assertEquals("# Walden\n\nThoreau\n\n"
                + "## Chapitre 1\n\n> un mot\n\n> une phrase entière\n\nà relire\n\n"
                + "## Chapitre 3\n\n> plus loin\n", HighlightsExport.markdown("Walden", "Thoreau", list, NAMES));
    }

    @Test public void aBookWithoutAuthorHasNoAuthorLine() {
        List<Highlight> list = Arrays.asList(new Highlight(1, 0.1, "un mot", 0, ""));
        assertEquals("# Notes\n\n## Chapitre 2\n\n> un mot\n", HighlightsExport.markdown("Notes", " ", list, NAMES));
    }

    @Test public void aNoteOfSeveralLinesStaysOneParagraphAndAPassageOneQuote() {
        List<Highlight> list = Arrays.asList(new Highlight(0, 0.1, "deux\nlignes", 0, "ligne une\nligne deux"));
        assertEquals("# T\n\n## Chapitre 1\n\n> deux lignes\n\nligne une\nligne deux\n",
                HighlightsExport.markdown("T", "", list, NAMES));
    }

    @Test public void theExportFileIsNamedAfterTheBookFile() {
        assertEquals("Walden.md", HighlightsExport.fileName("Walden.epub"));
        assertEquals("Mon livre v2.md", HighlightsExport.fileName("Mon livre v2.epub"));
        assertEquals("sans fin.md", HighlightsExport.fileName("sans fin"));
        assertEquals(".md", HighlightsExport.fileName(".epub"));
    }
}
