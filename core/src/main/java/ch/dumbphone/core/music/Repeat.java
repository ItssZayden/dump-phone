package ch.dumbphone.core.music;

/** What happens when a track ends. Books and podcasts always play with OFF. */
public enum Repeat {
    OFF("Répéter : non"), ALL("Répéter : tout"), ONE("Répéter : un");

    public final String label;

    Repeat(String label) {
        this.label = label;
    }

    /** The index to play after {@code index}, or -1 to stop. */
    public int after(int index, int size) {
        if (this == ONE) return index;
        if (index + 1 < size) return index + 1;
        return this == ALL ? 0 : -1;
    }

    /** The mode a tap on the repeat button moves to. */
    public Repeat next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
