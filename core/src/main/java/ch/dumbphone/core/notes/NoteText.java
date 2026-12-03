package ch.dumbphone.core.notes;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** What a note's plain text says about itself: its title, its preview, its file name. */
public final class NoteText {
    private static final int MAX_TITLE = 36;

    private NoteText() {}

    public static String title(String content) {
        List<String> lines = lines(content);
        if (lines.isEmpty()) return "Nouvelle note";
        String first = lines.get(0);
        return first.length() > MAX_TITLE ? first.substring(0, MAX_TITLE) + "…" : first;
    }

    public static String preview(String content) {
        List<String> lines = lines(content);
        return lines.size() > 1 ? lines.get(1) : "";
    }

    public static boolean isBlank(String content) {
        return lines(content).isEmpty();
    }

    /** A new note's file, named after the moment it was created. */
    public static String fileName(long epochMillis, TimeZone zone) {
        SimpleDateFormat format = new SimpleDateFormat("'note-'yyyyMMdd-HHmmss'.txt'", Locale.ROOT);
        format.setTimeZone(zone);
        return format.format(new Date(epochMillis));
    }

    private static List<String> lines(String content) {
        List<String> lines = new ArrayList<>();
        for (String line : content.split("\n")) {
            if (!line.trim().isEmpty()) lines.add(line.trim());
        }
        return lines;
    }
}
