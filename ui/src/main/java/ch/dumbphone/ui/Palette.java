package ch.dumbphone.ui;

import android.app.AlertDialog;
import ch.dumbphone.core.theme.Base;
import ch.dumbphone.core.theme.ThemeChoice;
import ch.dumbphone.core.theme.Tint;

/**
 * The colours of the current theme. {@link ThemedActivity} sets them once when a screen is created,
 * before any view reads them; a theme change recreates the screens.
 */
public final class Palette {
    public static int BACKGROUND;
    public static int LABEL;
    public static int SECONDARY;
    public static int TERTIARY;
    public static int CARD;
    public static int CARD_PRESSED;
    public static int ACCENT;
    /** A pale wash of the accent, behind a chosen chip or a badge. */
    public static int SOFT_ACCENT;
    /** The accent made deeper (light themes) or lighter (dark theme), for text on {@link #SOFT_ACCENT}. */
    public static int DEEP_ACCENT;
    /** Quiet text on an inverse card, whose background is {@link #LABEL}. */
    public static int INVERSE_SECONDARY;
    /** Text and marks on a filled accent button. */
    public static final int ON_ACCENT = 0xFFFFFFFF;
    private static boolean dark;

    static {
        use(ThemeChoice.DEFAULT);
    }

    private Palette() {}

    public static void use(ThemeChoice choice) {
        Base base = choice.base;
        BACKGROUND = base.background;
        LABEL = base.label;
        SECONDARY = base.secondary;
        TERTIARY = base.tertiary;
        CARD = base.card;
        CARD_PRESSED = base.cardPressed;
        ACCENT = choice.accentColor();
        SOFT_ACCENT = Tint.mix(BACKGROUND, ACCENT, 0.18);
        DEEP_ACCENT = Tint.mix(ACCENT, LABEL, 0.35);
        INVERSE_SECONDARY = Tint.mix(BACKGROUND, LABEL, 0.25);
        dark = base.dark;
    }

    /** System dialogs follow the theme: dark on the dark theme, light on the paper ones. */
    public static int dialogTheme() {
        return dark ? AlertDialog.THEME_DEVICE_DEFAULT_DARK : AlertDialog.THEME_DEVICE_DEFAULT_LIGHT;
    }
}
