package ch.dumbphone.core.reader;

import ch.dumbphone.core.Choices;
import java.util.Arrays;

/**
 * How books are laid out: font, text size, line spacing, margins on the sides and at the top and bottom, letters
 * made bolder, each a step in a fixed list; and the text justified, or set left (no wide gaps between words, but a
 * ragged edge). Settings kept before the lists grew still give the same values: each old step is in the new lists.
 */
public final class ReaderSettings {
    public static final int[] SIZES = {12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 24, 26, 28, 30, 32};
    public static final double[] SPACINGS = {1.2, 1.3, 1.4, 1.5, 1.6, 1.7, 1.8, 2.0};
    /** Left and right, in pixels; the gap between two pages is twice as wide. */
    public static final int[] MARGINS = {4, 8, 12, 16, 20, 24, 28, 36, 44};
    /** Top and bottom, in pixels. */
    public static final int[] VERTICALS = {0, 4, 8, 12, 16, 20, 28, 36};
    /** An outline around each letter, in pixels: the font looks bolder. */
    public static final double[] WEIGHTS = {0, 0.2, 0.4, 0.6};
    private static final String VERSION = "v2";
    private static final int[] OLD_SIZES = {14, 15, 16, 17, 18, 19, 20, 22, 24, 26, 28};
    private static final double[] OLD_SPACINGS = {1.3, 1.5, 1.7};
    private static final int[] OLD_MARGINS = {12, 20, 28};
    /** Close to the user's KOReader: Noto Serif, 18 px, lines at 1.5, 20 px margins all round, justified. */
    public static final ReaderSettings DEFAULT = new ReaderSettings(ReaderFont.NOTO_SERIF, 6, 3, 4, 5, 0, true);

    public final ReaderFont font;
    public final int size;
    public final int spacing;
    public final int margin;
    public final int vertical;
    public final int weight;
    public final boolean justified;

    private ReaderSettings(ReaderFont font, int size, int spacing, int margin, int vertical, int weight,
                           boolean justified) {
        this.font = font;
        this.size = size;
        this.spacing = spacing;
        this.margin = margin;
        this.vertical = vertical;
        this.weight = weight;
        this.justified = justified;
    }

    public ReaderSettings withSize(int step) {
        int next = Math.max(0, Math.min(SIZES.length - 1, size + step));
        return new ReaderSettings(font, next, spacing, margin, vertical, weight, justified);
    }

    /** Each {@code with} below takes a step of its list; a step outside the list changes nothing. */
    public ReaderSettings withSpacing(int step) {
        return checked(font, size, step, margin, vertical, weight, justified, this);
    }

    public ReaderSettings withMargin(int step) {
        return checked(font, size, spacing, step, vertical, weight, justified, this);
    }

    public ReaderSettings withVertical(int step) {
        return checked(font, size, spacing, margin, step, weight, justified, this);
    }

    public ReaderSettings withWeight(int step) {
        return checked(font, size, spacing, margin, vertical, step, justified, this);
    }

    public ReaderSettings withFont(ReaderFont chosen) {
        return new ReaderSettings(chosen, size, spacing, margin, vertical, weight, justified);
    }

    public ReaderSettings nextAlignment() {
        return new ReaderSettings(font, size, spacing, margin, vertical, weight, !justified);
    }

    public String alignmentLabel() {
        return justified ? "Justifié" : "À gauche";
    }

    public String spacingLabel() {
        return spacingLabels()[spacing];
    }

    public String marginLabel() {
        return marginLabels()[margin];
    }

    public String verticalLabel() {
        return verticalLabels()[vertical];
    }

    public String weightLabel() {
        return weightLabels()[weight];
    }

    /** "1,5", "2": as written in French. */
    public static String[] spacingLabels() {
        String[] labels = new String[SPACINGS.length];
        for (int i = 0; i < labels.length; i++) labels[i] = String.valueOf(SPACINGS[i]).replace(".0", "").replace('.', ',');
        return labels;
    }

    public static String[] sizeLabels() {
        return pixels(SIZES);
    }

    public static String[] marginLabels() {
        return pixels(MARGINS);
    }

    public static String[] verticalLabels() {
        return pixels(VERTICALS);
    }

    public static String[] weightLabels() {
        return new String[] {"normale", "+1", "+2", "+3"};
    }

    private static String[] pixels(int[] values) {
        String[] labels = new String[values.length];
        for (int i = 0; i < labels.length; i++) labels[i] = values[i] + " px";
        return labels;
    }

    public String encode() {
        return VERSION + " " + font.name() + " " + size + " " + spacing + " " + margin + " " + vertical + " " + weight
                + " " + (justified ? 1 : 0);
    }

    /**
     * Anything unreadable or out of range gives the defaults. Settings kept before the version mark name steps of
     * the old lists, and were justified until the alignment was kept.
     */
    public static ReaderSettings decode(String stored) {
        String[] f = String.valueOf(stored).split(" ");
        try {
            if (f.length == 8 && VERSION.equals(f[0])) return current(f);
            if (f.length == 4 || f.length == 5) return older(f);
        } catch (NumberFormatException e) {
            return DEFAULT;
        }
        return DEFAULT;
    }

    private static ReaderSettings current(String[] f) {
        return checked(Choices.decode(ReaderFont.class, f[1], null), Integer.parseInt(f[2]), Integer.parseInt(f[3]),
                Integer.parseInt(f[4]), Integer.parseInt(f[5]), Integer.parseInt(f[6]), !"0".equals(f[7]), DEFAULT);
    }

    /** Each old value is in the new lists, which are sorted: it is found by halving. */
    private static ReaderSettings older(String[] f) {
        int size = Integer.parseInt(f[1]), spacing = Integer.parseInt(f[2]), margin = Integer.parseInt(f[3]);
        boolean valid = inRange(size, OLD_SIZES.length) && inRange(spacing, OLD_SPACINGS.length)
                && inRange(margin, OLD_MARGINS.length);
        if (!valid) return DEFAULT;
        return checked(Choices.decode(ReaderFont.class, f[0], null), Arrays.binarySearch(SIZES, OLD_SIZES[size]),
                Arrays.binarySearch(SPACINGS, OLD_SPACINGS[spacing]), Arrays.binarySearch(MARGINS, OLD_MARGINS[margin]),
                Arrays.binarySearch(VERTICALS, OLD_MARGINS[margin]), 0, f.length == 4 || !"0".equals(f[4]), DEFAULT);
    }

    private static ReaderSettings checked(ReaderFont font, int size, int spacing, int margin, int vertical, int weight,
                                          boolean justified, ReaderSettings otherwise) {
        boolean valid = font != null && inRange(size, SIZES.length) && inRange(spacing, SPACINGS.length)
                && inRange(margin, MARGINS.length) && inRange(vertical, VERTICALS.length)
                && inRange(weight, WEIGHTS.length);
        return valid ? new ReaderSettings(font, size, spacing, margin, vertical, weight, justified) : otherwise;
    }

    private static boolean inRange(int index, int length) {
        return index >= 0 && index < length;
    }
}
