package ch.dumbphone.core.launcher;

/** The four flings the screens react to, read from a fling's distance and speed. */
public enum Swipe {
    NONE, UP, DOWN, LEFT, RIGHT;

    /** Pixels per second a fling needs to count. */
    public static final float MIN_SPEED = 800;

    public static Swipe of(float dx, float dy, float vx, float vy) {
        if (Math.abs(dx) > Math.abs(dy)) return along(vx, LEFT, RIGHT);
        return along(vy, UP, DOWN);
    }

    /** Left becomes right and right left: a book read from left to right turns the other way from a manga. */
    public Swipe mirrored() {
        if (this == LEFT) return RIGHT;
        return this == RIGHT ? LEFT : this;
    }

    /** {@code towardsMinus} for a fast negative speed, {@code towardsPlus} for a fast positive one. */
    private static Swipe along(float speed, Swipe towardsMinus, Swipe towardsPlus) {
        if (speed >= MIN_SPEED) return towardsPlus;
        return speed <= -MIN_SPEED ? towardsMinus : NONE;
    }
}
