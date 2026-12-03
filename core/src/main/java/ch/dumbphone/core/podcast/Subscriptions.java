package ch.dumbphone.core.podcast;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/** The followed shows, stored one per line as "url TAB title", and imported from OPML. */
public final class Subscriptions {
    private static final String TAB = "\t";

    private Subscriptions() {}

    public static String encode(List<Subscription> subs) {
        StringBuilder out = new StringBuilder();
        for (Subscription s : subs) out.append(s.url).append(TAB).append(s.title).append('\n');
        return out.toString();
    }

    public static List<Subscription> decode(String stored) {
        List<Subscription> subs = new ArrayList<>();
        if (stored == null) return subs;
        for (String line : stored.split("\n")) addLine(subs, line);
        return subs;
    }

    private static void addLine(List<Subscription> subs, String line) {
        String[] parts = line.split(TAB, 2);
        if (parts[0].trim().isEmpty()) return;
        subs.add(new Subscription(parts.length > 1 ? parts[1] : parts[0], parts[0].trim()));
    }

    public static List<Subscription> add(List<Subscription> subs, Subscription added) {
        List<Subscription> next = new ArrayList<>(subs);
        if (!next.contains(added)) next.add(added);
        return next;
    }

    public static List<Subscription> remove(List<Subscription> subs, String url) {
        List<Subscription> next = new ArrayList<>(subs);
        next.remove(new Subscription("", url));
        return next;
    }

    /** Keeps the feed, with the title its last refresh gave. */
    public static List<Subscription> retitle(List<Subscription> subs, String url, String title) {
        List<Subscription> next = new ArrayList<>(subs);
        int at = next.indexOf(new Subscription("", url));
        next.set(at, new Subscription(title, url));
        return next;
    }

    /** Every outline with a feed address, at any depth. */
    public static List<Subscription> fromOpml(InputStream in) throws IOException {
        NodeList outlines = outlines(in);
        List<Subscription> subs = new ArrayList<>();
        for (int i = 0; i < outlines.getLength(); i++) addOutline(subs, (Element) outlines.item(i));
        return subs;
    }

    private static NodeList outlines(InputStream in) throws IOException {
        try {
            return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in).getElementsByTagName("outline");
        } catch (SAXException | ParserConfigurationException e) {
            throw new IOException("OPML illisible : " + e.getMessage(), e);
        }
    }

    private static void addOutline(List<Subscription> subs, Element outline) {
        String url = outline.getAttribute("xmlUrl");
        if (url.isEmpty()) return;
        String title = outline.getAttribute("text");
        subs.add(new Subscription(title.isEmpty() ? outline.getAttribute("title") : title, url));
    }
}
