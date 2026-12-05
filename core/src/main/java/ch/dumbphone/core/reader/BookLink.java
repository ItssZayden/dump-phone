package ch.dumbphone.core.reader;

import java.util.List;
import java.util.regex.Pattern;

/** Where a link of the book leads: a chapter, and the element in it (its id), or "" for its start. */
public final class BookLink {
    /** "http:", "mailto:" and the like: the link leaves the book. */
    private static final Pattern ELSEWHERE = Pattern.compile("^[A-Za-z][A-Za-z0-9+.-]*:.*");

    public final int chapter;
    public final String anchor;

    private BookLink(int chapter, String anchor) {
        this.chapter = chapter;
        this.anchor = anchor;
    }

    /** Where {@code href}, written in chapter {@code from}, leads; null when it leaves the book or leads nowhere. */
    public static BookLink of(List<String> spine, int from, String href) {
        if (!inBook(spine, from, href)) return null;
        int chapter = href.startsWith("#") ? from : spine.indexOf(EpubPaths.resolve(spine.get(from), href));
        return chapter < 0 ? null : new BookLink(chapter, EpubPaths.anchor(href));
    }

    private static boolean inBook(List<String> spine, int from, String href) {
        return href != null && !ELSEWHERE.matcher(href).matches() && from >= 0 && from < spine.size();
    }
}
