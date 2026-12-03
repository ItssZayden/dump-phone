package ch.dumbphone.core.theme;

/** The look the user picked, stored as one line such as "CREME BLEU". */
public final class ThemeChoice {
    public static final ThemeChoice DEFAULT = new ThemeChoice(Base.SOMBRE, Accent.ROUGE);

    public final Base base;
    public final Accent accent;

    public ThemeChoice(Base base, Accent accent) {
        this.base = base;
        this.accent = accent;
    }

    public String encode() {
        return base.name() + " " + accent.name();
    }

    /** An unreadable base means the whole line is unreadable; an unreadable accent falls back alone. */
    public static ThemeChoice decode(String stored) {
        String[] parts = stored == null ? new String[0] : stored.trim().split(" ");
        Base base = parse(Base.class, parts, 0);
        if (base == null) return DEFAULT;
        Accent accent = parse(Accent.class, parts, 1);
        return new ThemeChoice(base, accent == null ? DEFAULT.accent : accent);
    }

    /** Null when that part is missing or not a known name. */
    private static <E extends Enum<E>> E parse(Class<E> type, String[] parts, int index) {
        if (parts.length <= index) return null;
        try {
            return Enum.valueOf(type, parts[index]);
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    public int accentColor() {
        return accent.color(base);
    }

    /** Two choices are the same when they are stored the same way. */
    @Override public boolean equals(Object o) {
        return o instanceof ThemeChoice && ((ThemeChoice) o).encode().equals(encode());
    }

    @Override public int hashCode() {
        return encode().hashCode();
    }
}
