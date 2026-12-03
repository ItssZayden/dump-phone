package ch.dumbphone.ui;

import java.util.Map;

/** Screens map gestures, keys or codes to actions; this runs the one that matches, if any. */
public final class Actions {
    private Actions() {}

    /** True when an action was found and run. */
    public static <K> boolean run(Map<K, Runnable> actions, K key) {
        Runnable action = actions.get(key);
        if (action != null) action.run();
        return action != null;
    }
}
