package ch.dumbphone.core.reader;

/**
 * The style sheet laid over every chapter: the reader's font, size, spacing and margins, the theme's
 * colours, and the columns that cut the chapter into screen-sized pages (one column per page).
 */
public final class ReaderCss {
    private static final String ROOT = "/__sumiflow/fonts/";

    private ReaderCss() {}

    public static String of(ReaderSettings s, int background, int text, int accent) {
        int margin = ReaderSettings.MARGINS[s.margin];
        int top = ReaderSettings.VERTICALS[s.vertical];
        int bottom = ReaderSettings.VERTICALS[s.bottom];
        return fontFaces(s.font)
                + "html { background: " + hex(background) + "; overflow: hidden; height: 100%; }\n"
                + "body { margin: 0 !important; padding: " + top + "px " + margin + "px " + bottom + "px; height: 100%;"
                + " box-sizing: border-box; -webkit-column-gap: " + 2 * margin + "px; -webkit-column-fill: auto;"
                + " font-size: " + ReaderSettings.SIZES[s.size] + "px !important;"
                + " background: " + hex(background) + " !important; }\n"
                + "body, body * { color: " + hex(contrasted(s, text, background)) + " !important; background-color: transparent !important;"
                + family(s.font) + " }\n"
                + "body p, body div, body li { line-height: " + ReaderSettings.SPACINGS[s.spacing] + " !important; }\n"
                + alignment(s)
                + weight(s)
                + words(s)
                + "a, a * { color: " + hex(accent) + " !important; text-decoration: none; }\n"
                + "img, svg, image { max-width: 100% !important; max-height: 95vh !important; height: auto; }\n"
                + "body span.sumi-mark { background-color: " + tint(accent, "0.3") + " !important; }\n"
                + "body span.sumi-hl { background-color: " + tint(accent, "0.2") + " !important; }\n"
                + "body span.sumi-pick { background-color: " + tint(accent, "0.5") + " !important; }\n";
    }

    /** Set left, the book's own justified text is set left too: many books justify their whole body. */
    private static String alignment(ReaderSettings s) {
        return s.justified ? "body p { text-align: justify; }\n" : "html body, body p { text-align: left; }\n";
    }

    /** Bolder letters: an outline of their own colour around each. */
    private static String weight(ReaderSettings s) {
        return onAll("-webkit-text-stroke", ReaderSettings.WEIGHTS[s.weight], "px");
    }

    /** More or less space between words; nothing at the book's own spacing. */
    private static String words(ReaderSettings s) {
        return onAll("word-spacing", ReaderSettings.WORDS[s.words], "em !important");
    }

    /** A rule for the whole text, left out at 0: the book keeps its own. */
    private static String onAll(String property, double value, String unit) {
        return value == 0 ? "" : "body, body * { " + property + ": " + value + unit + "; }\n";
    }

    /** The text faded toward the page by the contrast's share; at "Fort", black on a light page, white on a dark one. */
    private static int contrasted(ReaderSettings s, int text, int background) {
        double fade = ReaderSettings.CONTRASTS[s.contrast];
        if (fade >= 0) return mixed(text, background, fade);
        return light(background) ? 0xFF000000 : 0xFFFFFFFF;
    }

    private static int mixed(int from, int to, double share) {
        int mixed = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 0xFF;
            int b = to >> shift & 0xFF;
            mixed |= (int) Math.round(a + (b - a) * share) << shift;
        }
        return mixed;
    }

    private static boolean light(int argb) {
        return (argb >> 16 & 0xFF) + (argb >> 8 & 0xFF) + (argb & 0xFF) > 3 * 128;
    }

    /** The accent, see-through, behind words found by a search, highlighted, or being chosen. */
    private static String tint(int argb, String alpha) {
        return "rgba(" + (argb >> 16 & 0xFF) + ", " + (argb >> 8 & 0xFF) + ", " + (argb & 0xFF) + ", " + alpha + ")";
    }

    private static String family(ReaderFont font) {
        return font.files == null ? "" : " font-family: '" + font.label + "' !important;";
    }

    private static String fontFaces(ReaderFont font) {
        if (font.files == null) return "";
        return face(font, "Regular", "normal", "normal") + face(font, "Bold", "bold", "normal")
                + face(font, "Italic", "normal", "italic") + face(font, "BoldItalic", "bold", "italic");
    }

    private static String face(ReaderFont font, String style, String weight, String slant) {
        return "@font-face { font-family: '" + font.label + "'; src: url('" + ROOT + font.files + "-" + style
                + ".ttf'); font-weight: " + weight + "; font-style: " + slant + "; }\n";
    }

    private static String hex(int argb) {
        return String.format("#%06x", argb & 0xFFFFFF);
    }
}
