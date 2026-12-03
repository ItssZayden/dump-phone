package ch.dumbphone.core.reader;

/** The book fonts: two bundled with the app, or the phone's own serif. */
public enum ReaderFont {
    NOTO_SERIF("Noto Serif", "NotoSerif"), INTER("Inter", "Inter"), SYSTEM("Système", null);

    public final String label;
    /** Start of the bundled files' names; null for the phone's font. */
    public final String files;

    ReaderFont(String label, String files) {
        this.label = label;
        this.files = files;
    }

    public ReaderFont next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
