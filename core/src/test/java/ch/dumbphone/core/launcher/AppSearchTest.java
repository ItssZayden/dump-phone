package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class AppSearchTest {
    @Test public void anEmptySearchKeepsEveryApp() {
        assertTrue(AppSearch.matches("Chrome", ""));
        assertTrue(AppSearch.matches("Chrome", "  "));
    }

    @Test public void findsAPartOfTheNameWhateverTheCaseAndAccents() {
        assertTrue(AppSearch.matches("Météo", "meteo"));
        assertTrue(AppSearch.matches("Paramètres", "TRES"));
        assertTrue(AppSearch.matches("Chrome", " chr "));
        assertFalse(AppSearch.matches("Chrome", "kore"));
    }

    @Test public void keepsOnlyTheMatchingAppsInTheirOrder() {
        AppEntry chrome = new AppEntry("Chrome", "com.android.chrome", "Main");
        AppEntry horloge = new AppEntry("Horloge", "clock", "Main");
        AppEntry onde = new AppEntry("Onde", "ch.dumbphone.player", "Main");
        assertEquals(Arrays.asList(chrome, horloge), AppSearch.filter(Arrays.asList(chrome, horloge, onde), "h"));
        assertEquals(Collections.emptyList(), AppSearch.filter(Arrays.asList(chrome, onde), "x"));
    }

    @Test public void chipLabelsCountTheApps() {
        assertEquals("Apps · 12", AppSearch.chip("Apps", 12));
        assertEquals("Masquées · 0", AppSearch.chip("Masquées", 0));
    }
}
