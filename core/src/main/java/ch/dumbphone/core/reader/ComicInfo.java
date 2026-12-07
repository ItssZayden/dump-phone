package ch.dumbphone.core.reader;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The ComicInfo.xml that comic readers look for in a CBZ: here its title, its series and its author, so the
 * manga shelf can file the CBZ by author as the books are.
 */
public final class ComicInfo {
    /** The name of the entry in the archive. */
    public static final String ENTRY = "ComicInfo.xml";
    private static final Pattern WRITER = Pattern.compile("(?s)<Writer>(.*?)</Writer>");

    private ComicInfo() {}

    public static String xml(String title, String series, String writer) {
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<ComicInfo xmlns:xsi=\"http://www.w3.org/2001/"
                + "XMLSchema-instance\">\n  <Title>" + escape(title) + "</Title>\n  <Series>" + escape(series)
                + "</Series>\n  <Writer>" + escape(writer) + "</Writer>\n  <Manga>YesAndRightToLeft</Manga>\n"
                + "</ComicInfo>\n";
    }

    /** The author; "" when there is none. */
    public static String writer(String xml) {
        Matcher m = WRITER.matcher(String.valueOf(xml));
        return m.find() ? unescape(m.group(1)).trim() : "";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String unescape(String text) {
        return text.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
    }
}
