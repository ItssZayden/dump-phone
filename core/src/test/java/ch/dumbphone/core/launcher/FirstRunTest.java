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

    private static final AppEntry MARKOR = new AppEntry("Markor", "net.gsantner.markor", "Main");

    @Test public void pinsFollowThePreferredOrderAndSkipMissingApps() {
        assertEquals(Collections.singletonList(PLAYER.key()), FirstRun.pins(INSTALLED));
        assertEquals(Arrays.asList(PLAYER.key(), MARKOR.key()), FirstRun.pins(Arrays.asList(MARKOR, KOREADER, PLAYER)));
    }

    @Test public void koreaderIsTheReaderOndeReplaces() {
        assertEquals(new HashSet<>(Collections.singletonList(KOREADER.key())), FirstRun.koreader(INSTALLED));
    }

    @Test public void koreadersPinGoesToOndeInItsPlace() {
        List<String> pins = Arrays.asList(CLOCK.key(), KOREADER.key(), BROWSER.key());
        assertEquals(Arrays.asList(CLOCK.key(), PLAYER.key(), BROWSER.key()), FirstRun.ondeForKoreader(pins, INSTALLED));
    }

    @Test public void koreadersPinIsDroppedWhenOndeIsPinnedAlready() {
        List<String> pins = Arrays.asList(KOREADER.key(), CLOCK.key(), PLAYER.key());
        assertEquals(Arrays.asList(CLOCK.key(), PLAYER.key()), FirstRun.ondeForKoreader(pins, INSTALLED));
    }

    @Test public void koreadersPinIsDroppedWithoutOnde() {
        List<String> pins = Arrays.asList(KOREADER.key(), CLOCK.key());
        assertEquals(Collections.singletonList(CLOCK.key()), FirstRun.ondeForKoreader(pins, Arrays.asList(CLOCK, KOREADER)));
    }

    @Test public void pinsWithoutKoreaderStayAsTheUserChose() {
        List<String> pins = Arrays.asList(CLOCK.key(), BROWSER.key());
        assertEquals(pins, FirstRun.ondeForKoreader(pins, INSTALLED));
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
