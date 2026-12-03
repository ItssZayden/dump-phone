package ch.dumbphone.core.launcher;

/** One launchable activity, as the launcher lists it. */
public final class AppEntry {
    public final String label;
    public final String packageName;
    public final String className;

    public AppEntry(String label, String packageName, String className) {
        this.label = label;
        this.packageName = packageName;
        this.className = className;
    }

    /** Stable identity used for pins and hidden apps. */
    public String key() {
        return packageName + "/" + className;
    }

    @Override public boolean equals(Object o) {
        return o instanceof AppEntry && ((AppEntry) o).key().equals(key());
    }

    @Override public int hashCode() {
        return key().hashCode();
    }

    @Override public String toString() {
        return label;
    }
}
