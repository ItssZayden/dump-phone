package ch.dumbphone.core.shelf;

/** One book on a shelf, written or audio: what the library needs to file it and show it. */
public final class ShelfItem {
    /** Stable identity: positions are saved under it. */
    public final String key;
    public final String title;
    /** "" when unknown. */
    public final String author;
    /** The folder the book sits in under the shelf's root; "" at the root. */
    public final String collection;
    /** Share read or heard, from 0 to 1. */
    public final double progress;

    public ShelfItem(String key, String title, String author, String collection, double progress) {
        this.key = key;
        this.title = title;
        this.author = author;
        this.collection = collection;
        this.progress = progress;
    }
}
