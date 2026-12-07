package ch.dumbphone.core.reader;

/**
 * How the book is read, beside its layout: night colours, pages that turn by themselves, and the screen held
 * sideways. Each is a step in a fixed list; a tap goes to the next step. The light is {@link Frontlight}, shared by
 * all the readers. The timer is for one reading only, so it is not kept here, only its steps. Night has a third step, "auto": night from 21 h to 7 h.
 */
public final class Comfort {
    /** Seconds before the page turns by itself; 0 never. */
    public static final int[] TURNS = {0, 15, 30, 45, 60, 90, 120};
    /** Minutes of the timer; 0 off. */
    public static final int[] TIMERS = {0, 10, 15, 20, 30, 45, 60};
    public static final int NIGHT_BACKGROUND = 0xFF000000;
    /** Grey, not white: less light in the eyes in the dark. */
    public static final int NIGHT_TEXT = 0xFFB4B4B4;
    public static final int NIGHT_SECONDARY = 0xFF6E6E73;
    public static final Comfort DEFAULT = new Comfort(false, false, 0, false);
    /** Automatic night starts at this hour and ends at {@link #DAY_STARTS}. */
    public static final int NIGHT_STARTS = 21;
    public static final int DAY_STARTS = 7;

    public final boolean night;
    public final boolean autoNight;
    public final int turn;
    public final boolean landscape;

    private Comfort(boolean night, boolean autoNight, int turn, boolean landscape) {
        this.night = night;
        this.autoNight = autoNight;
        this.turn = turn;
        this.landscape = landscape;
    }

    /** Night: no, then yes, then auto, then no again. */
    public Comfort nextNight() {
        return new Comfort(!night && !autoNight, night, turn, landscape);
    }

    /** What is shown at {@code hour} (0 to 23): with automatic night, night from 21 h to 7 h. */
    public Comfort at(int hour) {
        boolean dark = hour >= NIGHT_STARTS || hour < DAY_STARTS;
        return new Comfort(night || autoNight && dark, autoNight, turn, landscape);
    }

    public Comfort withAutoNight(boolean on) {
        return new Comfort(night, on, turn, landscape);
    }

    public Comfort nextTurn() {
        return new Comfort(night, autoNight, (turn + 1) % TURNS.length, landscape);
    }

    public Comfort nextLandscape() {
        return new Comfort(night, autoNight, turn, !landscape);
    }

    public Comfort withNight(boolean on) {
        return new Comfort(on, autoNight, turn, landscape);
    }

    public Comfort withLandscape(boolean on) {
        return new Comfort(night, autoNight, turn, on);
    }

    /** Step {@code index} of {@link #TURNS}; out of the list, the turn stays. */
    public Comfort withTurn(int index) {
        return new Comfort(night, autoNight, inRange(index, TURNS.length) ? index : turn, landscape);
    }

    public static String[] turnLabels() {
        return labels(TURNS, "Jamais", " s", " min");
    }

    public static String[] timerLabels() {
        return labels(TIMERS, "Désactivé", " min", " h");
    }

    /** Step 0 is {@code off}; the others in {@code unit}, or in the next unit (60 times larger) when they are whole. */
    private static String[] labels(int[] steps, String off, String unit, String larger) {
        String[] labels = new String[steps.length];
        labels[0] = off;
        for (int i = 1; i < labels.length; i++) labels[i] = steps[i] % 60 == 0 ? steps[i] / 60 + larger : steps[i] + unit;
        return labels;
    }

    public long turnMillis() {
        return TURNS[turn] * 1000L;
    }

    public int background(int themed) {
        return night ? NIGHT_BACKGROUND : themed;
    }

    public int text(int themed) {
        return night ? NIGHT_TEXT : themed;
    }

    public int secondary(int themed) {
        return night ? NIGHT_SECONDARY : themed;
    }

    public String nightLabel() {
        return "Nuit : " + (autoNight && !night ? "auto" : yesNo(night));
    }

    public String turnLabel() {
        return "Page auto : " + (turn == 0 ? "non" : TURNS[turn] + " s");
    }

    public String landscapeLabel() {
        return "Paysage : " + yesNo(landscape);
    }

    private static String yesNo(boolean on) {
        return on ? "oui" : "non";
    }

    /** The first number holds night (1) and automatic night (2). */
    public String encode() {
        return ((night ? 1 : 0) + (autoNight ? 2 : 0)) + " " + turn + " " + (landscape ? 1 : 0);
    }

    /** Anything unreadable or out of range gives the defaults. Before, a light step came second: it is skipped. */
    public static Comfort decode(String stored) {
        String[] f = withoutOldLight(String.valueOf(stored).split(" "));
        if (f.length != 3) return DEFAULT;
        try {
            return checked(Integer.parseInt(f[0]), Integer.parseInt(f[1]), !"0".equals(f[2]));
        } catch (NumberFormatException e) {
            return DEFAULT;
        }
    }

    private static String[] withoutOldLight(String[] f) {
        return f.length == 4 ? new String[] {f[0], f[2], f[3]} : f;
    }

    private static Comfort checked(int nights, int turn, boolean landscape) {
        boolean valid = inRange(nights, 4) && inRange(turn, TURNS.length);
        return valid ? new Comfort((nights & 1) != 0, (nights & 2) != 0, turn, landscape) : DEFAULT;
    }

    private static boolean inRange(int index, int length) {
        return index >= 0 && index < length;
    }

    /** The timer's next step after {@code minutes}; from a value not in the list, the first step. */
    public static int nextTimer(int minutes) {
        int at = 0; // the step "off", also for a value not in the list
        for (int i = 1; i < TIMERS.length; i++) {
            if (TIMERS[i] == minutes) at = i;
        }
        return TIMERS[(at + 1) % TIMERS.length];
    }

    public static String timerLabel(int minutes) {
        return "Minuteur : " + (minutes == 0 ? "non" : minutes + " min");
    }
}
