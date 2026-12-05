package ch.dumbphone.core.launcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The ordered list of pinned app keys, and how it is stored as one string. */
public final class Pins {
    private static final String SEPARATOR = "\n";

    private Pins() {}

    /** Pins an app at the end, or unpins it; a full list stays as it is. */
    public static List<String> toggle(List<String> pins, String key) {
        List<String> next = new ArrayList<>(pins);
        if (next.remove(key) || wouldOverflow(pins, key)) return next;
        next.add(key);
        return next;
    }

    /** True when pinning {@code key} would go past the limit, so the pin is refused. */
    public static boolean wouldOverflow(List<String> pins, String key) {
        return !pins.contains(key) && pins.size() >= HomeLayout.MAX_PINNED;
    }

    /** {@code old}'s pin goes to {@code key} in the same place; it is only dropped when {@code key} is null or pinned. */
    public static List<String> replace(List<String> pins, String old, String key) {
        List<String> next = new ArrayList<>(pins);
        int at = next.indexOf(old);
        if (at < 0) return next;
        if (key == null || next.contains(key)) next.remove(at); else next.set(at, key);
        return next;
    }

    public static String encode(List<String> pins) {
        StringBuilder out = new StringBuilder();
        for (String key : pins) {
            if (out.length() > 0) out.append(SEPARATOR);
            out.append(key);
        }
        return out.toString();
    }

    public static List<String> decode(String stored) {
        if (stored == null || stored.isEmpty()) return Collections.emptyList();
        return new ArrayList<>(Arrays.asList(stored.split(SEPARATOR)));
    }
}
