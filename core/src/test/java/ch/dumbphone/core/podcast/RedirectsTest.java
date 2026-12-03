package ch.dumbphone.core.podcast;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class RedirectsTest {
    @Test public void threeHundredCodesWithALocationRedirect() {
        assertEquals("https://b/x", Redirects.target(301, "https://b/x"));
        assertEquals("/y", Redirects.target(302, "/y"));
        assertEquals("/z", Redirects.target(399, "/z"));
    }

    @Test public void otherCodesDoNot() {
        assertNull(Redirects.target(200, "https://b/x"));
        assertNull(Redirects.target(299, "https://b/x"));
        assertNull(Redirects.target(400, "https://b/x"));
    }

    @Test public void aRedirectWithoutLocationCannotBeFollowed() {
        assertNull(Redirects.target(302, null));
    }

    @Test public void threeHundredItselfRedirects() {
        assertEquals("https://b", Redirects.target(300, "https://b"));
    }
}
