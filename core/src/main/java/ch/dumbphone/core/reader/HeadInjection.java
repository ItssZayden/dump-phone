package ch.dumbphone.core.reader;

import java.util.Locale;

/** Puts SumiFlow's style sheet and page script into a chapter, at the end of its head. */
public final class HeadInjection {
    private HeadInjection() {}

    public static String into(String html, String extra) {
        String lower = html.toLowerCase(Locale.ROOT);
        int close = lower.indexOf("</head>");
        if (close >= 0) return html.substring(0, close) + extra + html.substring(close);
        return withNewHead(html, lower, extra);
    }

    /** No head: one goes right after the html tag, or before everything. */
    private static String withNewHead(String html, String lower, String extra) {
        int open = lower.indexOf("<html");
        int end = open < 0 ? 0 : html.indexOf('>', open) + 1;
        return html.substring(0, end) + "<head>" + extra + "</head>" + html.substring(end);
    }
}
