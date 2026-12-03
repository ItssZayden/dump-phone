package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

public class HomeLayoutTest {
    private static final AppEntry KOREADER = new AppEntry("KOReader", "org.koreader", "Main");
    private static final AppEntry ECHECS = new AppEntry("échecs", "org.chess", "Main");
    private static final AppEntry AGENDA = new AppEntry("Agenda", "com.agenda", "Main");
    private static final AppEntry BROWSER = new AppEntry("Internet", "com.browser", "Main");
    private static final AppEntry SELF = new AppEntry("Accueil", "ch.dumbphone.launcher", "Home");
    private static final List<AppEntry> INSTALLED = Arrays.asList(KOREADER, ECHECS, AGENDA, BROWSER, SELF);

    private static HomeLayout layout(List<String> pinned, String... hidden) {
        return HomeLayout.of(INSTALLED, pinned, new HashSet<>(Arrays.asList(hidden)), "ch.dumbphone.launcher");
    }

    @Test public void pinnedKeepTheUsersOrder() {
        HomeLayout l = layout(Arrays.asList(AGENDA.key(), KOREADER.key()));
        assertEquals(Arrays.asList(AGENDA, KOREADER), l.pinned());
    }

    @Test public void pinnedAppsNoLongerInstalledAreDropped() {
        HomeLayout l = layout(Arrays.asList("gone/App", KOREADER.key()));
        assertEquals(Collections.singletonList(KOREADER), l.pinned());
    }

    @Test public void drawerIsAlphabeticalIgnoringAccentsAndCase() {
        HomeLayout l = layout(Collections.<String>emptyList());
        assertEquals(Arrays.asList(AGENDA, ECHECS, BROWSER, KOREADER), l.drawer());
    }

    @Test public void drawerLeavesOutHiddenAppsAndTheLauncherItself() {
        HomeLayout l = layout(Collections.<String>emptyList(), BROWSER.key());
        assertEquals(Arrays.asList(AGENDA, ECHECS, KOREADER), l.drawer());
    }

    @Test public void hiddenAppsAreNotPinnedEither() {
        HomeLayout l = layout(Arrays.asList(BROWSER.key(), KOREADER.key()), BROWSER.key());
        assertEquals(Collections.singletonList(KOREADER), l.pinned());
    }

    @Test public void hiddenAppsAreListedApartAlphabetically() {
        HomeLayout l = layout(Collections.<String>emptyList(), KOREADER.key(), BROWSER.key());
        assertEquals(Arrays.asList(BROWSER, KOREADER), l.hidden());
    }

    @Test public void atMostFivePinnedApps() {
        List<AppEntry> many = Arrays.asList(
                new AppEntry("a", "p.a", "M"), new AppEntry("b", "p.b", "M"), new AppEntry("c", "p.c", "M"),
                new AppEntry("d", "p.d", "M"), new AppEntry("e", "p.e", "M"), new AppEntry("f", "p.f", "M"));
        List<String> keys = Arrays.asList("p.a/M", "p.b/M", "p.c/M", "p.d/M", "p.e/M", "p.f/M");
        HomeLayout l = HomeLayout.of(many, keys, Collections.<String>emptySet(), "self");
        assertEquals(HomeLayout.MAX_PINNED, l.pinned().size());
    }
}
