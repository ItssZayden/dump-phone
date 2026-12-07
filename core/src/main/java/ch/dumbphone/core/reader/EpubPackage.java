package ch.dumbphone.core.reader;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * An EPUB's package file: its title, first author and language, the chapter files in reading order,
 * where its table of contents is (an EPUB 2 NCX file, an EPUB 3 navigation page, or both), and which way its
 * pages turn.
 */
public final class EpubPackage {
    private static final String NCX_TYPE = "application/x-dtbncx+xml";

    public final String title;
    public final String author;
    /** As the book declares it, such as "fr"; "" when it does not. */
    public final String language;
    /** Archive paths of the chapters, in reading order. */
    public final List<String> spine;
    /** Archive path of the NCX file, or null. */
    public final String ncx;
    /** Archive path of the navigation page, or null. */
    public final String nav;
    /** The spine's {@code page-progression-direction} is "rtl", as in manga. */
    public final boolean rightToLeft;

    private EpubPackage(Reader r, List<String> spine, String ncx, String nav) {
        this.title = r.title.trim();
        this.author = r.author.trim();
        this.language = r.language.trim();
        this.spine = Collections.unmodifiableList(spine);
        this.ncx = ncx;
        this.nav = nav;
        this.rightToLeft = "rtl".equals(r.direction);
    }

    /** The package file's path, from META-INF/container.xml. */
    public static String rootfile(InputStream container) throws IOException {
        final String[] path = {null};
        read(container, new DefaultHandler() {
            @Override public void startElement(String uri, String local, String qName, Attributes attrs) {
                if (path[0] == null && "rootfile".equals(local)) path[0] = attrs.getValue("full-path");
            }
        });
        if (path[0] == null) throw new IOException("container.xml sans fichier de paquet");
        return path[0];
    }

    public static EpubPackage parse(InputStream opf, String opfPath) throws IOException {
        Reader reader = new Reader();
        read(opf, reader);
        List<String> spine = new ArrayList<>();
        for (String id : reader.order) addChapter(spine, reader.hrefs.get(id), opfPath);
        return new EpubPackage(reader, spine, resolved(opfPath, reader.ncxHref()), resolved(opfPath, reader.navHref));
    }

    private static void addChapter(List<String> spine, String href, String opfPath) {
        if (href != null) spine.add(EpubPaths.resolve(opfPath, href));
    }

    private static String resolved(String opfPath, String href) {
        return href == null ? null : EpubPaths.resolve(opfPath, href);
    }

    /** Parses an XML file of the book; a broken one is reported as unreadable. */
    static void read(InputStream in, DefaultHandler handler) throws IOException {
        try {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.newSAXParser().parse(in, handler);
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("fichier EPUB illisible", e);
        }
    }

    private static final class Reader extends DefaultHandler {
        final Map<String, String> hrefs = new HashMap<>();
        final List<String> order = new ArrayList<>();
        final StringBuilder text = new StringBuilder();
        String title = "";
        String author = "";
        String language = "";
        /** The spine's toc attribute names the NCX item; failing that, the NCX media type finds it. */
        String tocId;
        String ncxByType;
        String navHref;
        String direction;

        @Override public void startElement(String uri, String local, String qName, Attributes attrs) {
            text.setLength(0);
            if ("item".equals(local)) item(attrs);
            if ("itemref".equals(local)) order.add(attrs.getValue("idref"));
            if ("spine".equals(local)) spine(attrs);
        }

        private void spine(Attributes attrs) {
            tocId = attrs.getValue("toc");
            direction = attrs.getValue("page-progression-direction");
        }

        private void item(Attributes attrs) {
            String href = attrs.getValue("href");
            hrefs.put(attrs.getValue("id"), href);
            if (NCX_TYPE.equals(attrs.getValue("media-type"))) ncxByType = href;
            if (isNav(attrs.getValue("properties"))) navHref = href;
        }

        private static boolean isNav(String properties) {
            return properties != null && (" " + properties + " ").contains(" nav ");
        }

        String ncxHref() {
            String named = tocId == null ? null : hrefs.get(tocId);
            return named != null ? named : ncxByType;
        }

        @Override public void characters(char[] ch, int start, int length) {
            text.append(ch, start, length);
        }

        @Override public void endElement(String uri, String local, String qName) {
            if ("title".equals(local) && title.isEmpty()) title = text.toString();
            if ("creator".equals(local) && author.isEmpty()) author = text.toString();
            if ("language".equals(local) && language.isEmpty()) language = text.toString();
        }
    }
}
