package ch.dumbphone.core.learn;

/** A question and its answer. The question names the card: what the card remembers is kept under it. */
public final class Card {
    public final String front;
    public final String back;

    public Card(String front, String back) {
        this.front = front;
        this.back = back;
    }
}
