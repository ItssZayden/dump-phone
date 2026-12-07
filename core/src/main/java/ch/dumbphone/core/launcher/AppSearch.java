package ch.dumbphone.core.launcher;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The search field of the apps list: a part of the name, whatever its case and accents. */
public final class AppSearch {
    private AppSearch() {}

    public static boolean matches(String label, String query) {
        return plain(label).contains(plain(query.trim()));
    }

    public static List<AppEntry> filter(List<AppEntry> apps, String query) {
        List<AppEntry> kept = new ArrayList<>();
        for (AppEntry app : apps) if (matches(app.label, query)) kept.add(app);
        return kept;
    }

    /** "Apps · 12": a chip that says how many apps it holds. */
    public static String chip(String name, int count) {
        return name + " · " + count;
    }

    private static String plain(String text) {
        String split = Normalizer.normalize(text, Normalizer.Form.NFD);
        return split.replaceAll("\\p{M}", "").toLowerCase(Locale.FRENCH);
    }
}
