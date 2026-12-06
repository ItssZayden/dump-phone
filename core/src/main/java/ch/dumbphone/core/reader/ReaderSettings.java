package ch.dumbphone.core.reader;

import ch.dumbphone.core.Choices;
import java.util.Arrays;

/**
 * How books are laid out: font, text size, line spacing, margins on the sides, at the top and at the bottom, letters
 * made bolder, the space between words, the text's contrast, each a step in a fixed list; and the text justified, or
 * set left (no wide gaps between words, but a ragged edge). Settings kept before the lists grew still give the same
 * values: each old step is in the new lists, and the bottom margin starts as the top one.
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
    /** Added to the space between words, in em. */
    public static final double[] WORDS = {-0.08, 0, 0.15};
    /** How far the text fades toward the page; -1: the text is fully dark (or fully light at night). */
    public static final double[] CONTRASTS = {0.35, 0.18, 0, -1};
    private static final String VERSION = "v3";
    private static final String OLD_VERSION = "v2";
    private static final int[] OLD_SIZES = {14, 15, 16, 17, 18, 19, 20, 22, 24, 26, 28};
    private static final double[] OLD_SPACINGS = {1.3, 1.5, 1.7};
    private static final int[] OLD_MARGINS = {12, 20, 28};

    // the steps, in the order they are kept
    private static final int SIZE = 0, SPACING = 1, MARGIN = 2, TOP = 3, WEIGHT = 4, BOTTOM = 5, WORD = 6, CONTRAST = 7;
    private static final int[] LENGTHS = {SIZES.length, SPACINGS.length, MARGINS.length, VERTICALS.length,
            WEIGHTS.length, VERTICALS.length, WORDS.length, CONTRASTS.length};

    /** Close to the user's KOReader: Noto Serif, 18 px, lines at 1.5, 20 px margins all round, justified. */
    public static final ReaderSettings DEFAULT =
            new ReaderSettings(ReaderFont.NOTO_SERIF, new int[] {6, 3, 4, 5, 0, 5, 1, 2}, true);

    public final ReaderFont font;
    public final int size;
    public final int spacing;
    public final int margin;
    /** The top margin. */
    public final int vertical;
    public final int weight;
    public final int bottom;
    public final int words;
    public final int contrast;
    public final boolean justified;
    private final int[] steps;

    private ReaderSettings(ReaderFont font, int[] steps, boolean justified) {
        this.font = font;
        this.steps = steps;
        this.justified = justified;
        size = steps[SIZE];
        spacing = steps[SPACING];
        margin = steps[MARGIN];
        vertical = steps[TOP];
        weight = steps[WEIGHT];
        bottom = steps[BOTTOM];
        words = steps[WORD];
        contrast = steps[CONTRAST];
    }

    /** {@code step} more or less, up to the ends of the list. */
    public ReaderSettings withSize(int step) {
        return with(SIZE, Math.max(0, Math.min(SIZES.length - 1, size + step)));
    }

    /** Each {@code with} below takes a step of its list; a step outside the list changes nothing. */
    public ReaderSettings withSpacing(int step) {
        return with(SPACING, step);
    }

    public ReaderSettings withMargin(int step) {
        return with(MARGIN, step);
    }

    /** The top and the bottom margins together. */
    public ReaderSettings withVertical(int step) {
        return with(TOP, step).with(BOTTOM, step);
    }

    public ReaderSettings withTop(int step) {
        return with(TOP, step);
    }

    public ReaderSettings withBottom(int step) {
        return with(BOTTOM, step);
    }

    public ReaderSettings withWeight(int step) {
        return with(WEIGHT, step);
    }

    public ReaderSettings withWords(int step) {
        return with(WORD, step);
    }

    public ReaderSettings withContrast(int step) {
        return with(CONTRAST, step);
    }

    private ReaderSettings with(int which, int step) {
        int[] next = steps.clone();
        next[which] = step;
        return checked(font, next, justified, this);
    }

    public ReaderSettings withFont(ReaderFont chosen) {
        return new ReaderSettings(chosen, steps, justified);
    }

    public ReaderSettings nextAlignment() {
        return new ReaderSettings(font, steps, !justified);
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

    public String bottomLabel() {
        return verticalLabels()[bottom];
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

    /** KOReader's names for the space between words. */
    public static String[] wordLabels() {
        return new String[] {"Petit", "Moyen", "Grand"};
    }

    public static String[] contrastLabels() {
        return new String[] {"Faible", "Moyen", "Normal", "Fort"};
    }

    private static String[] pixels(int[] values) {
        String[] labels = new String[values.length];
        for (int i = 0; i < labels.length; i++) labels[i] = values[i] + " px";
        return labels;
    }

    /** "v3", the font, the steps from the size to the weight, the alignment, then the newer steps. */
    public String encode() {
        StringBuilder text = new StringBuilder(VERSION + " " + font.name());
        for (int i = SIZE; i <= WEIGHT; i++) text.append(' ').append(steps[i]);
        text.append(' ').append(justified ? 1 : 0);
        for (int i = BOTTOM; i <= CONTRAST; i++) text.append(' ').append(steps[i]);
        return text.toString();
    }

    /**
     * Anything unreadable or out of range gives the defaults. Settings kept before the newer steps take their
     * defaults, the bottom margin as the top one; before the version mark, they name steps of the old lists, and
     * were justified until the alignment was kept.
     */
    public static ReaderSettings decode(String stored) {
        String[] f = String.valueOf(stored).split(" ");
        try {
            return decoded(f);
        } catch (NumberFormatException e) {
            return DEFAULT;
        }
    }

    private static ReaderSettings decoded(String[] f) {
        if (f.length == 11 && VERSION.equals(f[0])) return current(f, f[8], f[9], f[10]);
        if (f.length == 8 && OLD_VERSION.equals(f[0])) return current(f, f[5], "1", "2");
        return f.length == 4 || f.length == 5 ? older(f) : DEFAULT;
    }

    private static ReaderSettings current(String[] f, String bottom, String words, String contrast) {
        int[] steps = {Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]), Integer.parseInt(f[5]),
                Integer.parseInt(f[6]), Integer.parseInt(bottom), Integer.parseInt(words), Integer.parseInt(contrast)};
        return checked(Choices.decode(ReaderFont.class, f[1], null), steps, !"0".equals(f[7]), DEFAULT);
    }

    /** Each old value is in the new lists, which are sorted: it is found by halving. */
    private static ReaderSettings older(String[] f) {
        int size = Integer.parseInt(f[1]), spacing = Integer.parseInt(f[2]), margin = Integer.parseInt(f[3]);
        boolean valid = inRange(size, OLD_SIZES.length) && inRange(spacing, OLD_SPACINGS.length)
                && inRange(margin, OLD_MARGINS.length);
        if (!valid) return DEFAULT;
        int vertical = Arrays.binarySearch(VERTICALS, OLD_MARGINS[margin]);
        int[] steps = {Arrays.binarySearch(SIZES, OLD_SIZES[size]), Arrays.binarySearch(SPACINGS, OLD_SPACINGS[spacing]),
                Arrays.binarySearch(MARGINS, OLD_MARGINS[margin]), vertical, 0, vertical, 1, 2};
        return checked(Choices.decode(ReaderFont.class, f[0], null), steps, f.length == 4 || !"0".equals(f[4]), DEFAULT);
    }

    private static ReaderSettings checked(ReaderFont font, int[] steps, boolean justified, ReaderSettings otherwise) {
        return font != null && allInRange(steps) ? new ReaderSettings(font, steps, justified) : otherwise;
    }

    private static boolean allInRange(int[] steps) {
        for (int i = 0; i < steps.length; i++) {
            if (!inRange(steps[i], LENGTHS[i])) return false;
        }
        return true;
    }

    private static boolean inRange(int index, int length) {
        return index >= 0 && index < length;
    }
}
