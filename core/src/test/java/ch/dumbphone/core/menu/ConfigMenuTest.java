package ch.dumbphone.core.menu;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class ConfigMenuTest {
    private int margin = 1;
    private int weight;
    private int changes;

    private ConfigMenu menu(int remembered) {
        return new ConfigMenu(Arrays.asList(
                ConfigMenu.Tab.of("appbar.crop",
                        ConfigMenu.Option.progress("Marges G/D", new String[] {"4", "8", "12"}, 1,
                                () -> margin, at -> { margin = at; changes++; })),
                ConfigMenu.Tab.of("appbar.contrast",
                        ConfigMenu.Option.toggle("Épaisseur de la police", new String[] {"0", "+1", "+2"}, 0,
                                () -> weight, at -> { weight = at; changes++; }))), remembered);
    }

    @Test public void itOpensOnTheTabUsedLastAndATapOnATabShowsIt() {
        ConfigMenu m = menu(1);
        assertEquals(1, m.tab());
        assertEquals("Épaisseur de la police", m.options().get(0).name());
        m.show(0);
        assertEquals(0, m.tab());
        assertEquals(2, m.tabCount());
        assertEquals("appbar.contrast", m.icon(1));
        assertEquals("Marges G/D", m.options().get(0).name());
    }

    @Test public void aTabKeptFromBeforeThatNoLongerExistsGivesTheFirst() {
        assertEquals(0, menu(2).tab());
        assertEquals(0, menu(-1).tab());
    }

    @Test public void aToggleSetsItsStepAndAProgressGoesOneStepAtATime() {
        ConfigMenu m = menu(1);
        ConfigMenu.Option bold = m.options().get(0);
        assertFalse(bold.isProgress());
        assertArrayEquals(new String[] {"0", "+1", "+2"}, bold.labels());
        bold.choose(2);
        assertEquals(2, weight);
        assertEquals(2, bold.at());
        m.show(0);
        ConfigMenu.Option sides = m.options().get(0);
        assertTrue(sides.isProgress());
        assertEquals(3, sides.count());
        sides.more();
        assertEquals(2, margin);
        sides.more();
        assertEquals(2, margin);
        sides.less();
        sides.less();
        sides.less();
        assertEquals(0, margin);
    }

    @Test public void choosingTheStepAlreadyChosenOrOutsideTheListChangesNothing() {
        ConfigMenu.Option sides = menu(0).options().get(0);
        sides.choose(1);
        sides.choose(3);
        sides.choose(-1);
        assertEquals(0, changes);
        assertEquals(1, margin);
    }

    @Test public void aLongPressShowsTheCurrentAndTheDefaultValueAsKoreader() {
        ConfigMenu.Option sides = menu(0).options().get(0);
        margin = 2;
        assertEquals("Marges G/D\n\nValeur actuelle : 12\nValeur par défaut : 8", sides.values());
    }
}
