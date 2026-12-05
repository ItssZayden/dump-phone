package ch.dumbphone.core.reader;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Where a book opens again: SumiFlow's own place or KOReader's, whichever was saved last. KOReader keeps its
 * exact place as a path in the chapter ("last_xpointer"); the page script follows it from the anchor
 * "sumi-xp-&lt;path&gt;", and falls back to the share of the chapter when the path leads nowhere.
 */
public final class Resume {
    public static final String XPOINTER = "sumi-xp-";
    private static final Pattern PATH = Pattern.compile(
            "\\[\"last_xpointer\"\\] = \"/body/DocFragment\\[([0-9]{1,6})\\](/[^\"]*)\"");

    public final int chapter;
    public final double fraction;
    public final String anchor;

    private Resume(int chapter, double fraction, String anchor) {
        this.chapter = chapter;
        this.fraction = fraction;
        this.anchor = anchor;
    }

    /**
     * {@code saved}: SumiFlow's encoded place, null before the first reading; {@code savedAt}: when, 0 when
     * unknown (kept, as before times were saved). {@code lua}: KOReader's sidecar, null or empty when there is none;
     * {@code luaAt}: when it was written.
     */
    public static Resume choose(String saved, long savedAt, String lua, long luaAt, long[] sizes) {
        boolean ours = saved != null && (lua == null || lua.isEmpty() || savedAt == 0 || savedAt >= luaAt);
        if (ours) {
            BookPosition at = BookPosition.decode(saved);
            return new Resume(at.chapter, at.fraction, "");
        }
        return koreader(lua, sizes);
    }

    private static Resume koreader(String lua, long[] sizes) {
        BookPosition share = BookPosition.locate(sizes, Math.max(0, KoreaderSidecar.percentFinished(lua)));
        Matcher m = PATH.matcher(lua == null ? "" : lua);
        int chapter = m.find() ? Integer.parseInt(m.group(1)) - 1 : -1;
        if (chapter < 0 || chapter >= sizes.length) return new Resume(share.chapter, share.fraction, "");
        double fraction = share.chapter == chapter ? share.fraction : 0;
        return new Resume(chapter, fraction, XPOINTER + m.group(2));
    }
}
