package ch.dumbphone.core.theme;

/** Colours made from the theme's own: a soft accent behind a chip, a quiet text on a dark card. */
public final class Tint {
    private Tint() {}

    /** {@code from} moved {@code amount} (0 to 1) of the way to {@code to}, channel by channel; always opaque. */
    public static int mix(int from, int to, double amount) {
        int mixed = 0xFF000000;
        for (int shift : new int[] {0, 8, 16}) mixed |= channel(from, to, amount, shift) << shift;
        return mixed;
    }

    private static int channel(int from, int to, double amount, int shift) {
        int a = (from >> shift) & 0xFF;
        int b = (to >> shift) & 0xFF;
        return (int) Math.round(a + (b - a) * amount);
    }
}
