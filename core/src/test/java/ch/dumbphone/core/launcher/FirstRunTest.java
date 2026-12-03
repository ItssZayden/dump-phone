package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

public class FirstRunTest {
    private static final AppEntry KOREADER = new AppEntry("KOReader", "org.koreader.launcher", "Main");
    private static final AppEntry PLAYER = new AppEntry("Livres audio", "ch.dumbphone.player", "Library");
    private static final AppEntry BROWSER = new AppEntry("Internet", "com.sec.android.app.sbrowser", "Main");
    private static final AppEntry CLOCK = new AppEntry("Horloge", "com.sec.clock", "Main");
    private static final List<AppEntry> INSTALLED = Arrays.asList(CLOCK, BROWSER, PLAYER, KOREADER);

    @Test public void pinsFollowThePreferredOrderAndSkipMissingApps() {
        assertEquals(Arrays.asList(KOREADER.key(), PLAYER.key()), FirstRun.pins(INSTALLED));
    }

    @Test public void distractingAppsStartHidden() {
        assertEquals(new HashSet<>(Collections.singletonList(BROWSER.key())), FirstRun.hidden(INSTALLED));
    }

    @Test public void browsersAndVideoAreSlowedDown() {
        assertTrue(FirstRun.isSlowed("com.sec.android.app.sbrowser"));
        assertTrue(FirstRun.isSlowed("com.google.android.youtube"));
        assertFalse(FirstRun.isSlowed("org.koreader.launcher"));
    }
}
