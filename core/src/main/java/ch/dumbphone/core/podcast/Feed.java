package ch.dumbphone.core.podcast;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * A podcast's RSS feed, reduced to what Onde shows: the show title and its audio episodes. Read as a
 * stream, because some feeds weigh several megabytes and the phone has little memory.
 */
public final class Feed {
    public final String title;
    public final List<FeedItem> items;

    private Feed(String title, List<FeedItem> items) {
        this.title = title;
        this.items = Collections.unmodifiableList(items);
    }

    public static Feed parse(InputStream in) throws IOException {
        Reader reader = new Reader();
        try {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.newSAXParser().parse(in, reader);
        } catch (SAXException | ParserConfigurationException e) {
            throw new IOException("Flux illisible : " + e.getMessage(), e);
        }
        if (!reader.sawChannel) throw new IOException("Flux illisible : pas de <channel>");
        return new Feed(reader.showTitle, reader.items);
    }

    /** Keeps the element path, so "title" is told apart under channel, item and image. */
    private static final class Reader extends DefaultHandler {
        final List<FeedItem> items = new ArrayList<>();
        final Deque<String> path = new ArrayDeque<>();
        final StringBuilder text = new StringBuilder();
        boolean sawChannel;
        String showTitle;
        String itemTitle, itemUrl, itemDate, itemDuration;

        @Override public void startElement(String uri, String local, String qName, Attributes attrs) {
            sawChannel |= "channel".equals(local);
            if ("item".equals(local)) startItem();
            if ("enclosure".equals(local) && "item".equals(path.peek())) itemUrl = attrs.getValue("url");
            path.push(local);
            text.setLength(0);
        }

        private void startItem() {
            itemTitle = null;
            itemUrl = null;
            itemDate = null;
            itemDuration = null;
        }

        @Override public void characters(char[] ch, int start, int length) {
            text.append(ch, start, length);
        }

        @Override public void endElement(String uri, String local, String qName) {
            path.pop();
            String parent = path.peek();
            String value = text.toString().trim();
            if ("channel".equals(parent)) onChannelChild(local, value);
            if ("item".equals(parent)) onItemChild(local, value);
            if ("item".equals(local)) endItem();
            text.setLength(0);
        }

        private void onChannelChild(String local, String value) {
            if ("title".equals(local) && showTitle == null) showTitle = value;
        }

        private void onItemChild(String local, String value) {
            if ("title".equals(local)) itemTitle = value;
            if ("pubDate".equals(local)) itemDate = value;
            if ("duration".equals(local)) itemDuration = value;
        }

        /** Items without an audio link (articles, announcements) are left out. */
        private void endItem() {
            if (itemUrl == null) return;
            items.add(new FeedItem(itemTitle, itemUrl, FeedItem.parseDate(itemDate), FeedItem.parseDuration(itemDuration)));
        }
    }
}
