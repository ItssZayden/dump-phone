package ch.dumbphone.core.dict;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/** The French Wikipédia's summary of a page: its first lines, asked by the page's title, with the source named. */
public final class Wikipedia {
    private static final String SUMMARY = "https://fr.wikipedia.org/api/rest_v1/page/summary/";

    /** When no answer came: the network is off, or the page does not exist (Wikipédia then answers 404). */
    public static final String UNREACHABLE = "Wikipédia ne répond pas : pas de réseau, ou pas de page pour ce mot.";

    private Wikipedia() {}

    public static String summaryUrl(String title) {
        try {
            return SUMMARY + URLEncoder.encode(title.trim().replace(' ', '_'), "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What the window shows for the page's summary ("extract"); null or empty when there is no such page. */
    public static String text(String extract) {
        String text = extract == null ? "" : extract.trim();
        return text.isEmpty() ? "Wikipédia n'a pas de page pour ce mot." : text + "\n\nSource : Wikipédia (CC BY-SA)";
    }
}
