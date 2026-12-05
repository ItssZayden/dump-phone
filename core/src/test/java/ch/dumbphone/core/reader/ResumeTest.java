package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ResumeTest {
    private static final long[] SIZES = {1000, 3000, 6000};
    private static final String STEVENSON = "    [\"last_xpointer\"] = \"/body/DocFragment[3]/body/section/div/p[20]/text()[6].373\",\n"
            + "    [\"percent_finished\"] = 0.5,\n";

    private static void assertResume(int chapter, double fraction, String anchor, Resume r) {
        assertEquals(chapter, r.chapter);
        assertEquals(fraction, r.fraction, 1e-9);
        assertEquals(anchor, r.anchor);
    }

    // --- KOReader's exact place

    @Test public void koreadersPlaceIsItsChapterAndThePathInsideIt() {
        Resume r = Resume.choose(null, 0, STEVENSON, 10, SIZES);
        assertResume(2, 1 / 6.0, "sumi-xp-/body/section/div/p[20]/text()[6].373", r);
    }

    @Test public void whenThePathIsLostTheShareOfTheChapterStillCountsOnlyInTheSameChapter() {
        String other = "[\"last_xpointer\"] = \"/body/DocFragment[1]/body/h2/text().0\",\n[\"percent_finished\"] = 0.5,";
        assertResume(0, 0, "sumi-xp-/body/h2/text().0", Resume.choose(null, 0, other, 10, SIZES));
    }

    @Test public void withoutAPathOnlyTheShareIsKept() {
        assertResume(2, 1 / 6.0, "", Resume.choose(null, 0, "[\"percent_finished\"] = 0.5,", 10, SIZES));
        String outside = "[\"last_xpointer\"] = \"/body/DocFragment[4]/body/p\",\n[\"percent_finished\"] = 0.5,";
        assertResume(2, 1 / 6.0, "", Resume.choose(null, 0, outside, 10, SIZES));
        String zero = "[\"last_xpointer\"] = \"/body/DocFragment[0]/body/p\",";
        assertResume(0, 0, "", Resume.choose(null, 0, zero, 10, SIZES));
        String strange = "[\"last_xpointer\"] = \"/html/body/p\",";
        assertResume(0, 0, "", Resume.choose(null, 0, strange, 10, SIZES));
    }

    @Test public void withNothingFromEitherTheBookStartsAtTheBeginning() {
        assertResume(0, 0, "", Resume.choose(null, 0, null, 0, SIZES));
        assertResume(0, 0, "", Resume.choose(null, 0, "", 10, SIZES));
    }

    // --- the newest of the two places wins

    @Test public void sumiflowsPlaceWinsWhenSavedAfterKoreaders() {
        assertResume(1, 0.25, "", Resume.choose("1:0.25", 20, STEVENSON, 10, SIZES));
        assertResume(1, 0.25, "", Resume.choose("1:0.25", 10, STEVENSON, 10, SIZES));
        assertResume(1, 0.25, "", Resume.choose("1:0.25", 20, null, 0, SIZES));
        assertResume(1, 0.25, "", Resume.choose("1:0.25", 5, "", 10, SIZES));
    }

    @Test public void koreadersPlaceWinsWhenSavedAfterSumiflows() {
        assertResume(2, 1 / 6.0, "sumi-xp-/body/section/div/p[20]/text()[6].373",
                Resume.choose("1:0.25", 9, STEVENSON, 10, SIZES));
    }

    @Test public void aSumiflowPlaceOfUnknownTimeIsKept() {
        assertResume(1, 0.25, "", Resume.choose("1:0.25", 0, STEVENSON, 10, SIZES));
    }
}
