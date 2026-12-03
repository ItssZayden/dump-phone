package ch.dumbphone.core.player;

import ch.dumbphone.core.Choices;

/** Playback speeds for books and podcasts; a tap on the button moves to the next one. */
public enum Speed {
    X0_75(0.75f, "0,75×"), X1(1f, "1×"), X1_25(1.25f, "1,25×"), X1_5(1.5f, "1,5×"), X1_75(1.75f, "1,75×"),
    X2(2f, "2×");

    public final float factor;
    public final String label;

    Speed(float factor, String label) {
        this.factor = factor;
        this.label = label;
    }

    public Speed next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static Speed decode(String stored) {
        return Choices.decode(Speed.class, stored, X1);
    }
}
