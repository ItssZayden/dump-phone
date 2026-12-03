package ch.dumbphone.core.launcher;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** What the launcher shows: the pinned apps, the alphabetical drawer, and the hidden apps apart. */
public final class HomeLayout {
    public static final int MAX_PINNED = 5;

    private final List<AppEntry> pinned;
    private final List<AppEntry> drawer;
    private final List<AppEntry> hidden;

    private HomeLayout(List<AppEntry> pinned, List<AppEntry> drawer, List<AppEntry> hidden) {
        this.pinned = Collections.unmodifiableList(pinned);
        this.drawer = Collections.unmodifiableList(drawer);
        this.hidden = Collections.unmodifiableList(hidden);
    }

    public static HomeLayout of(List<AppEntry> installed, List<String> pinnedKeys, Set<String> hiddenKeys,
                                String selfPackage) {
        Map<String, AppEntry> visible = new LinkedHashMap<>();
        List<AppEntry> hidden = new ArrayList<>();
        for (AppEntry app : installed) {
            if (app.packageName.equals(selfPackage)) continue;
            if (hiddenKeys.contains(app.key())) hidden.add(app); else visible.put(app.key(), app);
        }
        return new HomeLayout(pinned(visible, pinnedKeys), sorted(visible.values()), sorted(hidden));
    }

    private static List<AppEntry> pinned(Map<String, AppEntry> visible, List<String> pinnedKeys) {
        List<AppEntry> pinned = new ArrayList<>();
        for (String key : pinnedKeys) {
            AppEntry app = visible.get(key);
            if (app != null && pinned.size() < MAX_PINNED) pinned.add(app);
        }
        return pinned;
    }

    private static List<AppEntry> sorted(java.util.Collection<AppEntry> apps) {
        final Collator collator = Collator.getInstance(Locale.FRENCH);
        collator.setStrength(Collator.PRIMARY);
        List<AppEntry> list = new ArrayList<>(apps);
        Collections.sort(list, new Comparator<AppEntry>() {
            @Override public int compare(AppEntry a, AppEntry b) {
                return collator.compare(a.label, b.label);
            }
        });
        return list;
    }

    public List<AppEntry> pinned() {
        return pinned;
    }

    public List<AppEntry> drawer() {
        return drawer;
    }

    public List<AppEntry> hidden() {
        return hidden;
    }
}
