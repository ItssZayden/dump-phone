package ch.dumbphone.core.launcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The launcher's starting choices: what is pinned, what is hidden, what opens only after a pause. */
public final class FirstRun {
    /** Pinned on the first start, in this order, when installed. */
    static final List<String> PREFERRED = Arrays.asList(
            "org.koreader.launcher", "ch.dumbphone.player", "net.gsantner.markor");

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
        for (String pkg : PREFERRED) {
            for (AppEntry app : installed) {
                if (app.packageName.equals(pkg)) {
                    pins.add(app.key());
                    break;
                }
            }
        }
        return pins;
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
