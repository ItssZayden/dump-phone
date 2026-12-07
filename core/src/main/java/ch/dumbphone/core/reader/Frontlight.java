package ch.dumbphone.core.reader;

/**
 * The reader's own light, as KOReader's « Éclairage »: it sets the light of SumiFlow's window only, never the
 * phone's. From 1 to 100 %, or left to the system.
 */
public final class Frontlight {
    public static final Frontlight SYSTEM = new Frontlight(0);
    public static final Frontlight MIN = new Frontlight(1);
    public static final Frontlight MAX = new Frontlight(100);
    /** The light steps the book settings had before, in percent; step 0 was the system. */
    private static final int[] OLD_STEPS = {0, 5, 15, 30, 50, 75, 100};
    private static final int HALF = 50;

    /** 0 for the system. */
    public final int percent;

    private Frontlight(int percent) {
        this.percent = percent;
    }

    /** A chosen light, kept between 1 and 100 %. */
    public static Frontlight of(int percent) {
        return new Frontlight(Math.max(MIN.percent, Math.min(MAX.percent, percent)));
    }

    public boolean isSystem() {
        return percent == 0;
    }

    /** One step more; from the system, the step after half-way. */
    public Frontlight plus() {
        return of(start() + 1);
    }

    public Frontlight minus() {
        return of(start() - 1);
    }

    private int start() {
        return isSystem() ? HALF : percent;
    }

    /** For the window: -1 leaves the light to the system; 1 % is the least, as 0 would turn the screen off. */
    public float brightness() {
        return isSystem() ? -1f : percent / 100f;
    }

    public String label() {
        return isSystem() ? "Système" : percent + " %";
    }

    public String encode() {
        return String.valueOf(percent);
    }

    /** Anything unreadable or out of range is the system. */
    public static Frontlight decode(String stored) {
        try {
            return checked(Integer.parseInt(String.valueOf(stored)));
        } catch (NumberFormatException e) {
            return SYSTEM;
        }
    }

    private static Frontlight checked(int percent) {
        return percent >= MIN.percent && percent <= MAX.percent ? new Frontlight(percent) : SYSTEM;
    }

    /** The light the book settings kept before (their second number, a step), so that it is not lost. */
    public static Frontlight fromComfort(String stored) {
        String[] f = String.valueOf(stored).split(" ");
        return f.length == 4 ? fromStep(f[1]) : SYSTEM;
    }

    private static Frontlight fromStep(String step) {
        try {
            int at = Integer.parseInt(step);
            return at > 0 && at < OLD_STEPS.length ? of(OLD_STEPS[at]) : SYSTEM;
        } catch (NumberFormatException e) {
            return SYSTEM;
        }
    }
}
