package ch.dumbphone.core.theme;

/** The three looks: Apple-style dark, e-reader white, and cream paper. */
public enum Base {
    SOMBRE("Sombre", true, 0xFF000000, 0xFFFFFFFF, 0xFF8E8E93, 0xFF48484A, 0xFF1C1C1E, 0xFF2C2C2E),
    LISEUSE("Liseuse", false, 0xFFFFFFFF, 0xFF000000, 0xFF6E6E73, 0xFFC7C7CC, 0xFFF2F2F7, 0xFFE5E5EA),
    CREME("Crème", false, 0xFFF6F0E4, 0xFF2B2118, 0xFF7D6E5D, 0xFFD6CBB8, 0xFFEDE4D3, 0xFFE3D8C3);

    /** Name shown in the settings. */
    public final String title;
    public final boolean dark;
    public final int background;
    /** Main text colour. */
    public final int label;
    public final int secondary;
    public final int tertiary;
    public final int card;
    public final int cardPressed;

    Base(String title, boolean dark, int background, int label, int secondary, int tertiary, int card,
         int cardPressed) {
        this.title = title;
        this.dark = dark;
        this.background = background;
        this.label = label;
        this.secondary = secondary;
        this.tertiary = tertiary;
        this.card = card;
        this.cardPressed = cardPressed;
    }
}
