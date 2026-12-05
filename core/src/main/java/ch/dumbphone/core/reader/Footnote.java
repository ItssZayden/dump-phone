package ch.dumbphone.core.reader;

import java.util.regex.Pattern;

/** A note the text calls with a short sign ("12", "[3]", "*"): it opens over the page instead of leaving it. */
public final class Footnote {
    /** The longest note shown whole, in characters. */
    public static final int MOST = 1000;
    private static final Pattern CALL =
            Pattern.compile("[\\[(]?([0-9]{1,4}|[a-z]{1,2}|[ivxlc]{1,5}|[*\\u2020\\u2021\\u00a7]{1,3})[\\])]?\\.?");

    /** The arrow a note starts with, back to its call: the window has its own way back. */
    private static final String BACK = "^[\\u2191^] ?";

    private Footnote() {}

    /** A link calls a note when the book says so (epub:type "noteref"), or when its text is a number or a sign. */
    public static boolean isCall(String label, String type) {
        return String.valueOf(type).contains("noteref") || CALL.matcher(label.trim()).matches();
    }

    /** What opens over the page when the link is followed: the note's text, or "" when the page is left instead. */
    public static String popup(String label, String type, String raw) {
        return isCall(label, type) ? text(raw) : "";
    }

    /** The note's text on one line, without soft hyphens; a very long note is cut. */
    public static String text(String raw) {
        if (raw == null) return "";
        String text = raw.replace("­", "").replaceAll("[\\s\\u00a0]+", " ").trim().replaceFirst(BACK, "");
        return text.length() > MOST ? text.substring(0, MOST) + "…" : text;
    }
}
