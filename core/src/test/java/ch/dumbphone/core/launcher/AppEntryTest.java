package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class AppEntryTest {
    @Test public void sameActivityIsTheSameAppWhateverTheLabel() {
        AppEntry a = new AppEntry("Livres", "p", "C");
        AppEntry b = new AppEntry("Audio", "p", "C");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test public void differentActivitiesAreDifferentApps() {
        assertNotEquals(new AppEntry("x", "p", "A"), new AppEntry("x", "p", "B"));
    }

    @Test public void anAppIsNeverEqualToSomethingElse() {
        assertNotEquals(new AppEntry("x", "p", "A"), "p/A");
    }

    @Test public void itShowsItsLabel() {
        assertEquals("KOReader", new AppEntry("KOReader", "p", "A").toString());
    }
}
