package ch.dumbphone.core.learn;

/** What a card remembers: how long it waits between two reviews, how fast that grows, and the day it is due. */
public final class CardState {
    /** A card never seen. */
    public static final CardState NEW = new CardState(0, 2.5, 0);

    /** Days between the last review and the next; 0 for a card new or just forgotten. */
    public final int interval;
    /** What the interval is multiplied by after a good answer. */
    public final double ease;
    /** The local day the card comes back; 0 for a card never seen. */
    public final long due;

    public CardState(int interval, double ease, long due) {
        this.interval = interval;
        this.ease = ease;
        this.due = due;
    }

    public boolean isNew() {
        return due == 0;
    }
}
