package ch.dumbphone.sumiflow;

import android.view.KeyEvent;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.reader.TapZone;
import ch.dumbphone.ui.Actions;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * How the reader turns pages: taps on the sides, swipes and the volume keys go back or forward, a tap in
 * the middle opens the menu. Swipes and keys work only while the gate is open (a book loaded, a page
 * not zoomed).
 */
final class TurnControls {
    interface Gate {
        boolean open();
    }

    private final Map<TapZone, Runnable> taps = new EnumMap<>(TapZone.class);
    private final Map<Swipe, Runnable> swipes = new EnumMap<>(Swipe.class);
    private final Map<Integer, Runnable> keys = new HashMap<>();
    private final Gate gate;

    /** {@code forwardSwipe} is LEFT for books, RIGHT for manga read from right to left. */
    TurnControls(Runnable back, Runnable forward, Runnable menu, Swipe forwardSwipe, Gate gate) {
        this.gate = gate;
        taps.put(TapZone.BACK, back);
        taps.put(TapZone.FORWARD, forward);
        taps.put(TapZone.MENU, menu);
        swipes.put(forwardSwipe, forward);
        swipes.put(forwardSwipe == Swipe.LEFT ? Swipe.RIGHT : Swipe.LEFT, back);
        keys.put(KeyEvent.KEYCODE_VOLUME_DOWN, forward);
        keys.put(KeyEvent.KEYCODE_VOLUME_UP, back);
    }

    void tap(TapZone zone) {
        taps.get(zone).run();
    }

    boolean swipe(Swipe swipe) {
        return gate.open() && Actions.run(swipes, swipe);
    }

    boolean key(int code) {
        return gate.open() && Actions.run(keys, code);
    }
}
