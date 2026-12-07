package ch.dumbphone.sumiflow;

import ch.dumbphone.ui.Async;

/**
 * The next page, decoded while the reader looks at this one, so turning the page shows it at once. Only one page
 * is kept ahead: old phones have little memory.
 */
final class PageAhead {
    private String key = "";
    private PagePicture ready;

    /** The page under {@code wanted} if it is ready; null if it is not, or is still on its way. */
    PagePicture take(String wanted) {
        PagePicture found = wanted.equals(key) ? ready : null;
        key = "";
        ready = null;
        return found;
    }

    void load(final String wanted, Async.Work<PagePicture> work) {
        key = wanted;
        ready = null;
        Async.load(work, picture -> arrived(wanted, picture));
    }

    private void arrived(String wanted, PagePicture picture) {
        if (wanted.equals(key)) ready = picture;
    }
}
