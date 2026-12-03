package ch.dumbphone.core.podcast;

import static org.junit.Assert.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class SubscriptionsTest {
    private static final Subscription CODE = new Subscription("Le code a changé", "https://a.fr/code.xml");
    private static final Subscription CQFD = new Subscription("CQFD", "https://b.ch/cqfd.xml");

    @Test public void listRoundTripsThroughText() {
        List<Subscription> subs = Arrays.asList(CODE, CQFD);
        assertEquals(subs, Subscriptions.decode(Subscriptions.encode(subs)));
    }

    @Test public void nothingStoredIsNoSubscription() {
        assertEquals(Collections.<Subscription>emptyList(), Subscriptions.decode(null));
        assertEquals(Collections.<Subscription>emptyList(), Subscriptions.decode("\n \n"));
    }

    @Test public void addingTheSameFeedTwiceKeepsOne() {
        List<Subscription> once = Subscriptions.add(Collections.singletonList(CODE), new Subscription("x", CODE.url));
        assertEquals(Collections.singletonList(CODE), once);
    }

    @Test public void addingANewFeedAppendsIt() {
        assertEquals(Arrays.asList(CODE, CQFD), Subscriptions.add(Collections.singletonList(CODE), CQFD));
    }

    @Test public void removingDropsOnlyThatFeed() {
        assertEquals(Collections.singletonList(CQFD), Subscriptions.remove(Arrays.asList(CODE, CQFD), CODE.url));
    }

    @Test public void retitlingKeepsTheFeed() {
        List<Subscription> renamed = Subscriptions.retitle(Arrays.asList(CODE, CQFD), CQFD.url, "La Science CQFD");
        assertEquals("La Science CQFD", renamed.get(1).title);
        assertEquals(CODE, renamed.get(0));
    }

    @Test public void opmlOutlinesBecomeSubscriptions() throws IOException {
        String opml = "<?xml version=\"1.0\"?><opml version=\"2.0\"><body>"
                + "<outline type=\"rss\" text=\"Le code a changé\" xmlUrl=\"https://a.fr/code.xml\"/>"
                + "<outline text=\"Dossier\"><outline title=\"CQFD\" xmlUrl=\"https://b.ch/cqfd.xml\"/></outline>"
                + "</body></opml>";
        List<Subscription> subs = Subscriptions.fromOpml(new ByteArrayInputStream(opml.getBytes(StandardCharsets.UTF_8)));
        assertEquals(Arrays.asList(CODE, CQFD), subs);
    }

    @Test public void subscriptionsAreTheSameWhenTheirFeedIs() {
        assertEquals(CODE, new Subscription("Le code a changé", CODE.url));
        assertEquals(CODE.hashCode(), new Subscription("autre", CODE.url).hashCode());
        assertEquals(false, CODE.equals(CQFD));
        assertEquals(false, CODE.equals(CODE.url));
    }

    @Test public void eachLineIsAnAddressThenATitle() {
        List<Subscription> subs = Subscriptions.decode("https://a/feed\tMon podcast\nhttps://b/feed");
        assertEquals("https://a/feed", subs.get(0).url);
        assertEquals("Mon podcast", subs.get(0).title);
        assertEquals("https://b/feed", subs.get(1).title);
        assertEquals("https://b/feed", subs.get(1).url);
    }
}
