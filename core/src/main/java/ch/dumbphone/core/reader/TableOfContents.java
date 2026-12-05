package ch.dumbphone.core.reader;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.xml.sax.Attributes;
import org.xml.sax.helpers.DefaultHandler;

/** A book's table of contents, from its EPUB 2 NCX file or its EPUB 3 navigation page. */
public final class TableOfContents {
    private static final String OPS = "http://www.idpf.org/2007/ops";

    private TableOfContents() {}

    public static List<TocEntry> fromNcx(InputStream ncx, String ncxPath) throws IOException {
        NcxReader reader = new NcxReader(ncxPath);
        EpubPackage.read(ncx, reader);
        return reader.entries;
    }

    public static List<TocEntry> fromNav(InputStream nav, String navPath) throws IOException {
        NavReader reader = new NavReader(navPath);
        EpubPackage.read(nav, reader);
        return reader.entries;
    }

    /** Index in the spine of the chapter an entry leads to, or -1 if it is not one of the chapters. */
    public static int chapterOf(TocEntry entry, List<String> spine) {
        return spine.indexOf(entry.path);
    }

    /** The last entry that starts at or before {@code chapter}, or -1 when none does. */
    public static int current(List<TocEntry> toc, List<String> spine, int chapter) {
        int found = -1;
        for (int i = 0; i < toc.size(); i++) found = laterIfReached(found, i, chapterOf(toc.get(i), spine), chapter);
        return found;
    }

    private static int laterIfReached(int found, int index, int entryChapter, int chapter) {
        return entryChapter >= 0 && entryChapter <= chapter ? index : found;
    }

    /** What the reader calls the chapter: its table of contents entry, else its number. */
    public static String titleOf(List<TocEntry> toc, List<String> spine, int chapter) {
        int entry = current(toc, spine, chapter);
        return entry < 0 ? "Chapitre " + (chapter + 1) : toc.get(entry).title;
    }

    private static TocEntry entry(String title, String from, String href, int depth) {
        int hash = href.indexOf('#');
        String anchor = hash < 0 ? "" : href.substring(hash + 1);
        return new TocEntry(title.replaceAll("\\s+", " ").trim(), EpubPaths.resolve(from, href), anchor, depth);
    }

    /** navPoint elements nest; each has a label, then a content element pointing at the chapter. */
    private static final class NcxReader extends DefaultHandler {
        final List<TocEntry> entries = new ArrayList<>();
        final StringBuilder label = new StringBuilder();
        final String path;
        int depth;
        boolean inLabel;

        NcxReader(String path) {
            this.path = path;
        }

        @Override public void startElement(String uri, String local, String qName, Attributes attrs) {
            if ("navPoint".equals(local)) depth++;
            if ("navLabel".equals(local)) startLabel();
            if ("content".equals(local)) entries.add(entry(label.toString(), path, attrs.getValue("src"), depth - 1));
        }

        private void startLabel() {
            inLabel = true;
            label.setLength(0);
        }

        @Override public void characters(char[] ch, int start, int length) {
            if (inLabel) label.append(ch, start, length);
        }

        @Override public void endElement(String uri, String local, String qName) {
            if ("navPoint".equals(local)) depth--;
            if ("navLabel".equals(local)) inLabel = false;
        }
    }

    /** Inside the nav marked "toc": nested ordered lists of links. */
    private static final class NavReader extends DefaultHandler {
        final List<TocEntry> entries = new ArrayList<>();
        final StringBuilder title = new StringBuilder();
        final String path;
        boolean inToc;
        int lists;
        String href;

        NavReader(String path) {
            this.path = path;
        }

        @Override public void startElement(String uri, String local, String qName, Attributes attrs) {
            if ("nav".equals(local)) inToc = isToc(attrs.getValue(OPS, "type"));
            if (inToc && "ol".equals(local)) lists++;
            if (inToc && "a".equals(local)) startLink(attrs.getValue("href"));
        }

        private static boolean isToc(String type) {
            return type != null && type.contains("toc");
        }

        private void startLink(String link) {
            href = link;
            title.setLength(0);
        }

        @Override public void characters(char[] ch, int start, int length) {
            if (href != null) title.append(ch, start, length);
        }

        @Override public void endElement(String uri, String local, String qName) {
            if ("ol".equals(local) && inToc) lists--;
            if ("a".equals(local) && href != null) endLink();
            if ("nav".equals(local)) inToc = false;
        }

        private void endLink() {
            entries.add(entry(title.toString(), path, href, lists - 1));
            href = null;
        }
    }

    /** The lines of a table of contents as shown: entries under a heading are indented. */
    public static String[] lines(List<? extends Heading> entries) {
        String[] lines = new String[entries.size()];
        for (int i = 0; i < lines.length; i++) lines[i] = indented(entries.get(i).depth(), entries.get(i).title());
        return lines;
    }

    private static String indented(int depth, String title) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < depth; i++) line.append("    ");
        return line.append(title).toString();
    }
}
