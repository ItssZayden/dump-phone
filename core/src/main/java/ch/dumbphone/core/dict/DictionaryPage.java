package ch.dumbphone.core.dict;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the definition window shows: each dictionary's title in bold above its entry, or why there is none.
 * Android 4.4 shows no HTML lists, so their items become lines starting "1. " or "• ".
 */
public final class DictionaryPage {
    private static final Pattern LIST_TAG = Pattern.compile("(?i)<(/?)(ol|ul|li)\\b[^>]*>");
    private static final int DOTTED = -1;
    private DictionaryPage() {}

    public static String html(List<Definition> found, int dictionaries) {
        if (dictionaries == 0) return "Pas de dictionnaire : copie-les (format StarDict) dans le dossier Dictionnaires.";
        if (found.isEmpty()) return "Aucun dictionnaire ne connaît ce mot.";
        StringBuilder page = new StringBuilder();
        for (Definition d : found) page.append("<br><br><b>").append(escape(d.dictionary)).append("</b><br>").append(lines(d.html));
        return page.substring("<br><br>".length());
    }

    static String lines(String html) {
        Deque<int[]> lists = new ArrayDeque<>();
        Matcher tag = LIST_TAG.matcher(html);
        StringBuffer out = new StringBuffer();
        while (tag.find()) tag.appendReplacement(out, replacement(lists, tag.group(1) + tag.group(2).toLowerCase(Locale.ROOT)));
        return tag.appendTail(out).toString();
    }

    /** An item gets its line and number; a list's end closes its last line. */
    private static String replacement(Deque<int[]> lists, String tag) {
        switch (tag) {
            case "ol": lists.push(new int[] {0}); return "";
            case "ul": lists.push(new int[] {DOTTED}); return "";
            case "li": return "<br>" + mark(lists.peek());
            case "/ol": case "/ul": lists.poll(); return "<br>";
            default: return "";
        }
    }

    private static String mark(int[] list) {
        if (list == null || list[0] == DOTTED) return "• ";
        return ++list[0] + ". ";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
