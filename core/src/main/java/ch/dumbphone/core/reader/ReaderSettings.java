package ch.dumbphone.core.reader;

import ch.dumbphone.core.Choices;

/**
 * How books are laid out: font, text size, line spacing and margins, each a step in a fixed range; and the text
 * justified, or set left (no wide gaps between words, but a ragged edge).
 */
public final class ReaderSettings {
    public static final int[] SIZES = {14, 15, 16, 17, 18, 19, 20, 22, 24, 26, 28};
    public static final double[] SPACINGS = {1.3, 1.5, 1.7};
    public static final int[] MARGINS = {12, 20, 28};
    public static final String[] SPACING_LABELS = {"Serré", "Normal", "Aéré"};
    public static final String[] MARGIN_LABELS = {"Étroites", "Moyennes", "Larges"};
    /** Close to the user's KOReader: Noto Serif, 18 px, airy lines, medium margins. */
    public static final ReaderSettings DEFAULT = new ReaderSettings(ReaderFont.NOTO_SERIF, 4, 1, 1, true);

    public final ReaderFont font;
    public final int size;
    public final int spacing;
    public final int margin;
    public final boolean justified;

    private ReaderSettings(ReaderFont font, int size, int spacing, int margin, boolean justified) {
        this.font = font;
        this.size = size;
        this.spacing = spacing;
        this.margin = margin;
        this.justified = justified;
    }

    public ReaderSettings withSize(int step) {
        return new ReaderSettings(font, Math.max(0, Math.min(SIZES.length - 1, size + step)), spacing, margin, justified);
    }

    public ReaderSettings nextSpacing() {
        return new ReaderSettings(font, size, (spacing + 1) % SPACINGS.length, margin, justified);
    }

    public ReaderSettings nextMargin() {
        return new ReaderSettings(font, size, spacing, (margin + 1) % MARGINS.length, justified);
    }

    public ReaderSettings withFont(ReaderFont chosen) {
        return new ReaderSettings(chosen, size, spacing, margin, justified);
    }

    public ReaderSettings nextAlignment() {
        return new ReaderSettings(font, size, spacing, margin, !justified);
    }

    public String alignmentLabel() {
        return justified ? "Justifié" : "À gauche";
    }

    public String spacingLabel() {
        return SPACING_LABELS[spacing];
    }

    public String marginLabel() {
        return MARGIN_LABELS[margin];
    }

    public String encode() {
        return font.name() + " " + size + " " + spacing + " " + margin + " " + (justified ? 1 : 0);
    }

    /** Anything unreadable or out of range gives the defaults; settings kept before the alignment are justified. */
    public static ReaderSettings decode(String stored) {
        String[] f = String.valueOf(stored).split(" ");
        if (f.length != 4 && f.length != 5) return DEFAULT;
        try {
            return checked(Choices.decode(ReaderFont.class, f[0], null), Integer.parseInt(f[1]),
                    Integer.parseInt(f[2]), Integer.parseInt(f[3]), f.length == 4 || !"0".equals(f[4]));
        } catch (NumberFormatException e) {
            return DEFAULT;
        }
    }

    private static ReaderSettings checked(ReaderFont font, int size, int spacing, int margin, boolean justified) {
        boolean valid = font != null && inRange(size, SIZES.length) && inRange(spacing, SPACINGS.length)
                && inRange(margin, MARGINS.length);
        return valid ? new ReaderSettings(font, size, spacing, margin, justified) : DEFAULT;
    }

    private static boolean inRange(int index, int length) {
        return index >= 0 && index < length;
    }
}
