package ch.dumbphone.core.backup;

import ch.dumbphone.core.Days;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A backup of the apps' own data in one zip archive on the SD card: the settings copies and the reading log
 * (.dumbphone), the cards and the progress of Apprendre, and the podcasts subscribed to. Books, music and episodes
 * stay out: they are large and can be copied again. Paths are relative to the SD card, with "/" between folders.
 */
public final class Backup {
    /** The folder of the archives, on the SD card. */
    public static final String FOLDER = "Sauvegardes";
    /** The folders kept whole. */
    public static final String[] FOLDERS = {".dumbphone", "Apprendre"};
    /** The single files kept. */
    public static final String[] FILES = {"Podcasts/.abonnements.txt"};
    /** How many archives stay; the older ones go when a new one is made. */
    public static final int KEEP = 5;

    private static final Pattern ARCHIVE = Pattern.compile("dumbphone-(\\d{4})-(\\d{2})-(\\d{2})-(\\d{2})(\\d{2})(\\d{2})\\.zip");
    private static final Pattern SETTINGS = Pattern.compile("\\.dumbphone/([^/]+)-reglages\\.tsv");
    /** Files half written, or marks that an app must take its settings again. */
    private static final String[] SKIPPED = {".part", ".nouveau", ".reprendre"};

    private Backup() {}

    /** True for a file of the apps' data, whole, that stays inside its folder. */
    public static boolean kept(String path) {
        return safe(path) && !skipped(path) && (inFolder(path) || isFile(path));
    }

    /** No ".." or empty step, no "\", not from the root: the file cannot land outside the SD card's folders. */
    private static boolean safe(String path) {
        if (path.contains("\\")) return false;
        for (String step : path.split("/", -1)) {
            if (step.isEmpty() || step.equals("..") || step.equals(".")) return false;
        }
        return true;
    }

    private static boolean skipped(String path) {
        for (String end : SKIPPED) {
            if (path.endsWith(end)) return true;
        }
        return false;
    }

    private static boolean inFolder(String path) {
        for (String folder : FOLDERS) {
            if (path.startsWith(folder + "/")) return true;
        }
        return false;
    }

    private static boolean isFile(String path) {
        for (String file : FILES) {
            if (path.equals(file)) return true;
        }
        return false;
    }

    /** "dumbphone-2026-12-06-135007.zip": names sort as their times do; two archives never share a second. */
    public static String name(int year, int month, int day, int hour, int minute, int second) {
        return String.format(Locale.ROOT, "dumbphone-%04d-%02d-%02d-%02d%02d%02d.zip", year, month, day, hour, minute,
                second);
    }

    /** The archives among the names of the folder's files, the newest first. */
    public static List<String> archives(List<String> names) {
        List<String> archives = new ArrayList<>();
        for (String name : names) {
            if (ARCHIVE.matcher(name).matches()) archives.add(name);
        }
        Collections.sort(archives, Collections.reverseOrder());
        return archives;
    }

    /** The archives past the {@value #KEEP} newest, to delete. */
    public static List<String> extra(List<String> names) {
        List<String> archives = archives(names);
        return archives.subList(Math.min(KEEP, archives.size()), archives.size());
    }

    /** True when no archive was made on this day ("2026-12-06"): the daily backup is still to do. */
    public static boolean isDue(List<String> archives, String date) {
        for (String archive : archives) {
            if (archive.startsWith("dumbphone-" + date + "-")) return false;
        }
        return true;
    }

    /**
     * "6 déc. 2026 à 13:50" for each archive, from its name; "à 13:50:07" when another archive has the same minute,
     * so that no two look alike.
     */
    public static List<String> labels(List<String> archives) {
        List<String> labels = new ArrayList<>();
        for (String archive : archives) labels.add(label(archive, sharesMinute(archive, archives)));
        return labels;
    }

    private static boolean sharesMinute(String archive, List<String> archives) {
        int same = 0;
        for (String other : archives) {
            if (minute(other).equals(minute(archive))) same++;
        }
        return same > 1;
    }

    /** The name without its seconds: "dumbphone-2026-12-06-1350". */
    private static String minute(String archive) {
        return archive.replaceFirst("\\d\\d\\.zip$", "");
    }

    private static String label(String archive, boolean seconds) {
        Matcher m = ARCHIVE.matcher(archive);
        m.matches();
        return Integer.parseInt(m.group(3)) + " " + Days.MONTHS[Integer.parseInt(m.group(2)) - 1] + " " + m.group(1)
                + " à " + m.group(4) + ":" + m.group(5) + (seconds ? ":" + m.group(6) : "");
    }

    public static String saved(int files) {
        return "Sauvegarde faite : " + files(files);
    }

    public static String restored(int files) {
        return "Données remises : " + files(files);
    }

    private static String files(int count) {
        return count + (count > 1 ? " fichiers" : " fichier");
    }

    /** "sumiflow" for ".dumbphone/sumiflow-reglages.tsv": an app whose settings come back from the archive. */
    public static String settingsCopy(String path) {
        Matcher m = SETTINGS.matcher(path);
        return m.matches() ? m.group(1) : null;
    }
}
