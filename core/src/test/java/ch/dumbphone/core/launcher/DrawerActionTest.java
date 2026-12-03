package ch.dumbphone.core.launcher;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class DrawerActionTest {
    /** Records what an action asked the store to do. */
    private static final class Recorder implements DrawerAction.Target {
        final List<String> calls = new ArrayList<>();

        @Override public void setHidden(String key, boolean hide) {
            calls.add((hide ? "hide " : "show ") + key);
        }

        @Override public void togglePin(String key) {
            calls.add("pin " + key);
        }
    }

    @Test public void visibleUnpinnedAppOffersPinAndHide() {
        assertArrayEquals(new String[] {"Épingler à l'accueil", "Masquer"}, DrawerAction.labels(false, false));
    }

    @Test public void visiblePinnedAppOffersUnpinAndHide() {
        assertArrayEquals(new String[] {"Retirer de l'accueil", "Masquer"}, DrawerAction.labels(false, true));
    }

    @Test public void hiddenAppOffersOnlyShow() {
        assertArrayEquals(new String[] {"Afficher"}, DrawerAction.labels(true, false));
    }

    @Test public void choicesDoWhatTheirLabelsSay() {
        Recorder store = new Recorder();
        DrawerAction.at(false, false, 0).apply(store, "k");
        DrawerAction.at(false, true, 1).apply(store, "k");
        DrawerAction.at(true, false, 0).apply(store, "k");
        List<String> expected = new ArrayList<>();
        expected.add("pin k");
        expected.add("hide k");
        expected.add("show k");
        assertEquals(expected, store.calls);
    }
}
