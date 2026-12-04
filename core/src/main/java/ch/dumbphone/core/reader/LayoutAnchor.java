package ch.dumbphone.core.reader;

/**
 * Keeps the reader at the same words while the font or the margins change several times in a row. Each new
 * layout starts its page a little before the character it opens at; anchoring the next change on that new
 * start would slide back a little more each time, so the first character is kept until a page is turned.
 */
public final class LayoutAnchor {
    private String anchor;
    private int chapter = -1;
    private int page = -1;
    private boolean landing;

    /** A chapter is being laid out again to open at {@code anchor}. */
    public void opening(int chapter, String anchor) {
        this.anchor = anchor;
        this.chapter = chapter;
        this.landing = true;
    }

    /** A layout is done; the first one after {@link #opening} shows the page the anchor is on. */
    public void laidOut(int page) {
        if (!landing) return;
        this.page = page;
        this.landing = false;
    }

    /** The anchor to open at again, while the reader is still on the page it led to; else null. */
    public String reusable(int chapter, int page) {
        return chapter == this.chapter && (landing || page == this.page) ? anchor : null;
    }
}
