package ch.dumbphone.core.launcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The quote's markup: **bold**, _italic_, *accent colour*, and ***bold in the accent colour***.
 * Markers nest to combine styles ("**_bold italic_**"). A marker without its closing twin stays as
 * written, so "5 * 3" and "nom_de_fichier" read normally.
 */
public final class QuoteMarkup {
    public enum Style { BOLD, ACCENT, ITALIC }

    /** Checked in this order, so "***" wins over "**", and "**" over "*". */
    private enum Marker {
        BOLD_ACCENT("***", Style.BOLD, Style.ACCENT),
        BOLD("**", Style.BOLD),
        ACCENT("*", Style.ACCENT),
        ITALIC("_", Style.ITALIC);

        final String text;
        final List<Style> styles;

        Marker(String text, Style... styles) {
            this.text = text;
            this.styles = Arrays.asList(styles);
        }

        static Marker at(String source, int index) {
            for (Marker marker : values()) {
                if (source.startsWith(marker.text, index)) return marker;
            }
            return null;
        }
    }

    /** One styled part of {@link #text}: start inclusive, end exclusive. */
    public static final class Span {
        public final int start;
        public final int end;
        public final Style style;

        Span(int start, int end, Style style) {
            this.start = start;
            this.end = end;
            this.style = style;
        }
    }

    /** The quote without its markers. */
    public final String text;
    /** Outer parts before the parts nested in them. */
    public final List<Span> spans;

    private QuoteMarkup(String text, List<Span> spans) {
        this.text = text;
        this.spans = Collections.unmodifiableList(spans);
    }

    public static QuoteMarkup parse(String source) {
        StringBuilder out = new StringBuilder();
        List<Span> spans = new ArrayList<>();
        int i = 0;
        while (i < source.length()) i = step(source, i, out, spans);
        return new QuoteMarkup(out.toString(), spans);
    }

    /** Reads one character or one marked part starting at {@code i}; returns where to continue. */
    private static int step(String source, int i, StringBuilder out, List<Span> spans) {
        Marker marker = Marker.at(source, i);
        if (marker == null) {
            out.append(source.charAt(i));
            return i + 1;
        }
        int open = i + marker.text.length();
        int close = source.indexOf(marker.text, open);
        if (close < 0) {
            out.append(marker.text);
            return open;
        }
        addPart(out, spans, parse(source.substring(open, close)), marker);
        return close + marker.text.length();
    }

    /** Adds a marked part: its own styles over all of it, then whatever is nested inside, moved into place. */
    private static void addPart(StringBuilder out, List<Span> spans, QuoteMarkup inner, Marker marker) {
        if (inner.text.isEmpty()) return;
        int start = out.length();
        for (Style style : marker.styles) spans.add(new Span(start, start + inner.text.length(), style));
        for (Span nested : inner.spans) spans.add(new Span(start + nested.start, start + nested.end, nested.style));
        out.append(inner.text);
    }
}
