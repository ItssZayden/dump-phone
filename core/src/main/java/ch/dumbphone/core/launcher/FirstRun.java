package ch.dumbphone.core.launcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The launcher's starting choices: what is pinned, what is hidden, what opens only after a pause. */
public final class FirstRun {
    private static final String ONDE = "ch.dumbphone.player";
    /** The reader SumiFlow, in Onde, replaces. */
    private static final String KOREADER = "org.koreader.launcher";

    /** Pinned on the first start, when installed. The phone has no notes, calls or texts app any more. */
    static final List<String> PREFERRED = Collections.singletonList(ONDE);

    /** Hidden on the first start; the user can show them again. */
    static final Set<String> DISTRACTING = new HashSet<>(Arrays.asList(
            "com.sec.android.app.sbrowser", "com.sec.android.app.sbrowsertry", "com.android.chrome",
            "com.google.android.youtube", "com.android.email", "com.samsung.everglades.video",
            "com.sec.android.app.videoplayer", "com.sec.knox.store", "com.android.vending"));

    /** Open only after a short countdown, even when shown. */
    static final Set<String> SLOWED = new HashSet<>(Arrays.asList(
            "com.sec.android.app.sbrowser", "com.sec.android.app.sbrowsertry", "com.android.chrome",
            "com.google.android.youtube", "com.android.vending"));

    /** Apps that Onde (podcasts, music) and this launcher replace: hidden once, the user may show them again. */
    static final Set<String> REPLACED = new HashSet<>(Arrays.asList(
            "de.danoeh.antennapod", "com.poupa.vinylmusicplayer", "fr.neamar.kiss"));

    private FirstRun() {}

    public static Set<String> replaced(List<AppEntry> installed) {
        return keysIn(installed, REPLACED);
    }

    public static List<String> pins(List<AppEntry> installed) {
        List<String> pins = new ArrayList<>();
        for (String pkg : PREFERRED) addIfInstalled(pins, firstKey(installed, pkg));
        return pins;
    }

    private static void addIfInstalled(List<String> pins, String key) {
        if (key != null) pins.add(key);
    }

    /** The key of the first installed app from {@code pkg}; null when none is installed. */
    private static String firstKey(List<AppEntry> installed, String pkg) {
        for (AppEntry app : installed) {
            if (app.packageName.equals(pkg)) return app.key();
        }
        return null;
    }

    /** KOReader's keys: hidden once SumiFlow takes its place. */
    public static Set<String> koreader(List<AppEntry> installed) {
        return keysIn(installed, Collections.singleton(KOREADER));
    }

    /** KOReader's pin goes to Onde, in the same place; pins without KOReader stay as the user chose them. */
    public static List<String> ondeForKoreader(List<String> pins, List<AppEntry> installed) {
        List<String> next = pins;
        for (String key : koreader(installed)) next = Pins.replace(next, key, firstKey(installed, ONDE));
        return next;
    }

    public static Set<String> hidden(List<AppEntry> installed) {
        return keysIn(installed, DISTRACTING);
    }

    /** Keys of the installed apps whose package is in {@code packages}. */
    private static Set<String> keysIn(List<AppEntry> installed, Set<String> packages) {
        Set<String> keys = new HashSet<>();
        for (AppEntry app : installed) {
            if (packages.contains(app.packageName)) keys.add(app.key());
        }
        return keys;
    }

    public static boolean isSlowed(String packageName) {
        return SLOWED.contains(packageName);
    }
}
