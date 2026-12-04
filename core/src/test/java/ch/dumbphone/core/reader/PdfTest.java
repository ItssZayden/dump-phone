package ch.dumbphone.core.reader;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class PdfTest {
    private static final int WHITE = 0xffffffff;
    private static final int INK = 0xff202020;
    private static final int W = 200;
    private static final int H = 300;

    private static int[] page(int paper) {
        int[] px = new int[W * H];
        Arrays.fill(px, paper);
        return px;
    }

    private static void ink(int[] px, int left, int top, int right, int bottom) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) px[y * W + x] = INK;
        }
    }

    @Test public void aBlankPageIsKeptWhole() {
        assertArrayEquals(new int[] {0, 0, W, H}, PageCrop.content(page(WHITE), W, H));
    }

    @Test public void theInkIsKeptWithASmallMargin() {
        int[] px = page(WHITE);
        ink(px, 20, 50, 40, 80);
        assertArrayEquals(new int[] {14, 44, 46, 86}, PageCrop.content(px, W, H));
    }

    @Test public void theMarginStopsAtThePageEdge() {
        int[] px = page(WHITE);
        ink(px, 0, 0, 10, 10);
        ink(px, 190, 290, 200, 300);
        assertArrayEquals(new int[] {0, 0, W, H}, PageCrop.content(px, W, H));
    }

    @Test public void aLoneSpeckOfDustIsNotInk() {
        int[] px = page(WHITE);
        ink(px, 20, 50, 40, 80);
        ink(px, 150, 10, 151, 11);
        assertArrayEquals(new int[] {14, 44, 46, 86}, PageCrop.content(px, W, H));
    }

    @Test public void greyScannedPaperIsNotInk() {
        int[] px = page(0xffc8c4bc);
        ink(px, 20, 50, 40, 80);
        assertArrayEquals(new int[] {14, 44, 46, 86}, PageCrop.content(px, W, H));
    }

    @Test public void aTallRegionFillsTheScreenHeight() {
        PageFit fit = PageFit.of(new float[] {0, 0, 1, 1}, 200, 400, 540, 960);
        assertEquals(2.4f, fit.scale, 1e-4);
        assertEquals(480, fit.width);
        assertEquals(960, fit.height);
        assertEquals(0f, fit.left, 1e-3);
        assertEquals(0f, fit.top, 1e-3);
    }

    @Test public void aWideRegionFillsTheScreenWidthFromItsCorner() {
        PageFit fit = PageFit.of(new float[] {0.1f, 0.2f, 0.6f, 0.45f}, 200, 200, 540, 960);
        assertEquals(5.4f, fit.scale, 1e-4);
        assertEquals(540, fit.width);
        assertEquals(270, fit.height);
        assertEquals(108f, fit.left, 1e-2);
        assertEquals(216f, fit.top, 1e-2);
    }

    @Test public void theDocumentKeepsWhatAnySamplePageInks() {
        float[] one = PageCrop.share(new int[] {14, 44, 46, 86}, W, H);
        float[] both = PageCrop.union(one, PageCrop.share(new int[] {100, 10, 150, 20}, W, H));
        assertArrayEquals(new float[] {0.07f, 10 / 300f, 0.75f, 86 / 300f}, both, 1e-5f);
    }

    @Test public void theUnionTakesEachSideFromThePageThatGoesFurthest() {
        float[] a = {0.3f, 0.05f, 0.6f, 0.95f};
        float[] b = {0.1f, 0.2f, 0.9f, 0.7f};
        float[] both = {0.1f, 0.05f, 0.9f, 0.95f};
        assertArrayEquals(both, PageCrop.union(a, b), 0f);
        assertArrayEquals(both, PageCrop.union(b, a), 0f);
    }

    /** A white page of 10 by 10 pixels, small enough that one dark pixel counts and no margin is added. */
    private static int[] small(int at, int colour) {
        int[] px = new int[100];
        Arrays.fill(px, WHITE);
        px[at] = colour;
        return px;
    }

    @Test public void onASmallPageOneDarkPixelIsTheContentEvenInACorner() {
        assertArrayEquals(new int[] {0, 0, 1, 1}, PageCrop.content(small(0, INK), 10, 10));
        assertArrayEquals(new int[] {9, 9, 10, 10}, PageCrop.content(small(99, INK), 10, 10));
        assertArrayEquals(new int[] {0, 0, 10, 10}, PageCrop.content(small(0, WHITE), 10, 10));
    }

    @Test public void brightColoursAndMidGreyAreNotInk() {
        int[] whole = {0, 0, 10, 10};
        assertArrayEquals(whole, PageCrop.content(small(55, 0xffff8000), 10, 10));
        assertArrayEquals(whole, PageCrop.content(small(55, 0xff00ff00), 10, 10));
        assertArrayEquals(whole, PageCrop.content(small(55, 0xffc864ff), 10, 10));
        assertArrayEquals(whole, PageCrop.content(small(55, 0xff808080), 10, 10));
        assertArrayEquals(new int[] {5, 5, 6, 6}, PageCrop.content(small(55, 0xff7f7f7f), 10, 10));
    }

    @Test public void theSamplePagesAreSpreadOverTheDocumentPastItsCover() {
        assertArrayEquals(new int[] {65, 130, 195, 261, 326, 391, 456}, PageCrop.samples(522));
        assertArrayEquals(new int[] {0, 1, 2}, PageCrop.samples(3));
        assertArrayEquals(new int[] {0}, PageCrop.samples(1));
    }

    @Test public void theSavedPageComesBackWithinTheDocument() {
        assertEquals(7, PdfPosition.startPage("0:7", 0.9, 10));
        assertEquals(9, PdfPosition.startPage("0:30", 0, 10));
    }

    @Test public void withoutASavedPageKoreaderProgressIsUsed() {
        assertEquals(4, PdfPosition.startPage(null, 0.5, 10));
        assertEquals(9, PdfPosition.startPage(null, 1.0, 10));
        assertEquals(0, PdfPosition.startPage(null, -1, 10));
        assertEquals(9, PdfPosition.startPage(null, 1.5, 10));
    }

    @Test public void aTypedPageNumberLeadsToThatPage() {
        assertEquals(11, PdfPosition.typedPage("12", 100));
        assertEquals(11, PdfPosition.typedPage(" 12 ", 100));
        assertEquals(0, PdfPosition.typedPage("0", 100));
        assertEquals(99, PdfPosition.typedPage("999", 100));
    }

    @Test public void somethingElseTypedLeadsNowhere() {
        assertEquals(-1, PdfPosition.typedPage("", 100));
        assertEquals(-1, PdfPosition.typedPage("douze", 100));
        assertEquals(-1, PdfPosition.typedPage("99999999999", 100));
    }

    @Test public void aCropIsKeptAsTextAndReadBack() {
        float[] crop = {0.07f, 0.125f, 0.75f, 0.9f};
        assertArrayEquals(crop, PageCrop.decode(PageCrop.encode(crop)), 0f);
    }

    @Test public void noOrBrokenTextGivesNoCrop() {
        assertEquals(null, PageCrop.decode(null));
        assertEquals(null, PageCrop.decode("0.1,0.2"));
        assertEquals(null, PageCrop.decode("a,b,c,d"));
    }

    private static final List<PdfOutline.Entry> OUTLINE = Arrays.asList(
            new PdfOutline.Entry("Préface", 0, 2),
            new PdfOutline.Entry("Démarrage rapide", 0, 12),
            new PdfOutline.Entry("Installation", 1, 16),
            new PdfOutline.Entry("Les bases", 0, 30));

    @Test public void theCurrentEntryIsTheLastOneStartedAlready() {
        assertEquals(-1, PdfOutline.current(OUTLINE, 0));
        assertEquals(0, PdfOutline.current(OUTLINE, 2));
        assertEquals(1, PdfOutline.current(OUTLINE, 15));
        assertEquals(2, PdfOutline.current(OUTLINE, 16));
        assertEquals(3, PdfOutline.current(OUTLINE, 500));
    }

    @Test public void entriesUnderAHeadingAreIndented() {
        assertArrayEquals(new String[] {"Préface", "Démarrage rapide", "    Installation", "Les bases"},
                TableOfContents.lines(OUTLINE));
    }

    @Test public void anEntryWithoutTitleShowsAnEmptyLine() {
        assertEquals("", new PdfOutline.Entry(null, 0, 3).title);
    }
}
