package ch.dumbphone.core.notes;

/** Deleted notes wait thirty days in the trash before they are gone for good. */
public final class Trash {
    private static final long DAY = 86_400_000L;
    public static final int KEEP_DAYS = 30;

    private Trash() {}

    private static final String SEPARATOR = "__";

    /**
     * The deletion time goes into the file name: changing a file's date is not reliable on the SD card
     * of Android 4.4, and an old note must not look thirty days in the trash the moment it arrives.
     */
    public static String trashedName(String name, long now) {
        return now + SEPARATOR + name;
    }

    public static String originalName(String trashed) {
        int cut = trashed.indexOf(SEPARATOR);
        return cut < 0 ? trashed : trashed.substring(cut + SEPARATOR.length());
    }

    /** Unreadable names count as deleted just now, so nothing is erased by mistake. */
    public static long deletedAt(String trashed) {
        int cut = trashed.indexOf(SEPARATOR);
        try {
            return Long.parseLong(trashed.substring(0, Math.max(cut, 0)));
        } catch (NumberFormatException noDate) {
            return Long.MAX_VALUE;
        }
    }

    public static boolean isExpired(long trashedAt, long now) {
        return now - trashedAt > KEEP_DAYS * DAY;
    }

    /** What the trash shows under a note. */
    public static String left(long trashedAt, long now) {
        long days = KEEP_DAYS - (now - trashedAt) / DAY;
        if (days <= 0) return "Supprimée aujourd'hui";
        return "Supprimée dans " + days + (days == 1 ? " jour" : " jours");
    }
}
