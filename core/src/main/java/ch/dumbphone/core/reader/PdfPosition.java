package ch.dumbphone.core.reader;

/** Where a PDF opens: on the page saved last time, else where KOReader stopped, else at the start. */
public final class PdfPosition {
    private PdfPosition() {}

    /** {@code koreaderShare} is KOReader's share read (negative when unknown); a page counts as read once shown. */
    public static int startPage(String saved, double koreaderShare, int pages) {
        if (saved != null) return MangaPosition.decode(saved).pageIn(pages);
        return Math.max(0, Math.min(pages - 1, (int) Math.round(koreaderShare * pages) - 1));
    }

    /** The page a typed number leads to, kept within the document; -1 when what was typed is no number. */
    public static int typedPage(String typed, int pages) {
        try {
            return Math.max(0, Math.min(pages - 1, Integer.parseInt(typed.trim()) - 1));
        } catch (NumberFormatException notANumber) {
            return -1;
        }
    }
}
