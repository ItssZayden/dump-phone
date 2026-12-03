package ch.dumbphone.core.podcast;

/** A show the user follows: its feed address, and the title the feed gave it. */
public final class Subscription {
    public final String title;
    public final String url;

    public Subscription(String title, String url) {
        this.title = title;
        this.url = url;
    }

    /** The feed address is the identity: the title may change when the feed is refreshed. */
    @Override public boolean equals(Object o) {
        return o instanceof Subscription && ((Subscription) o).url.equals(url);
    }

    @Override public int hashCode() {
        return url.hashCode();
    }

    @Override public String toString() {
        return title;
    }
}
