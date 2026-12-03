package ch.dumbphone.core.theme;

/** The one colour used sparingly: active items, progress, today. */
public enum Accent {
    ROUGE("Rouge", 0xFFFF3B30),
    ORANGE("Orange", 0xFFFF7A00),
    VERT("Vert", 0xFF30B050),
    BLEU("Bleu", 0xFF0A84FF),
    VIOLET("Violet", 0xFFAF52DE),
    ROSE("Rose", 0xFFFF2D55),
    /** No colour at all: the accent is the text colour of the chosen base. */
    ENCRE("Encre", 0);

    public final String title;
    private final int color;

    Accent(String title, int color) {
        this.title = title;
        this.color = color;
    }

    public int color(Base base) {
        return this == ENCRE ? base.label : color;
    }
}
