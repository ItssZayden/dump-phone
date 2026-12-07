package ch.dumbphone.core.reader;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The series a manga file belongs to, read from its name: what comes before its volume or chapter. */
public final class MangaSeries {
    /** "T01", "Tome 1", "Vol. 3", "Volume 2", "Chapitre 12", "Chap 1", "episode 1", or a number at the end. */
    private static final Pattern VOLUME = Pattern.compile("(?iu)^(.+?)[\\s,\\-–]+"
            + "(?:t\\d+\\b|tome\\b|vol(?:ume)?\\b|chap(?:itre)?\\b|[ée]pisode\\b|\\d+$).*$");

    private MangaSeries() {}

    public static String of(String name) {
        Matcher m = VOLUME.matcher(name.trim());
        return m.matches() ? m.group(1).trim() : name.trim();
    }
}
