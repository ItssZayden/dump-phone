package ch.dumbphone.core.shelf;

import ch.dumbphone.core.launcher.Pins;
import java.util.ArrayList;
import java.util.List;

/** The keys of the books opened last, the latest first. */
public final class Recent {
    private Recent() {}

    /** One key per line, as the pinned apps are kept. */
    public static String encode(List<String> keys) {
        return Pins.encode(keys);
    }

    public static List<String> decode(String kept) {
        return Pins.decode(kept);
    }

    /** {@code key} goes to the front; the list keeps at most {@code max} keys. */
    public static List<String> push(List<String> keys, String key, int max) {
        List<String> next = new ArrayList<>(keys);
        next.remove(key);
        next.add(0, key);
        return new ArrayList<>(next.subList(0, Math.min(max, next.size())));
    }
}
