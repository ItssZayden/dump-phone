package ch.dumbphone.core.reader;

/**
 * How the book is read, beside its layout: night colours, the screen's light, pages that turn by themselves, and
 * the screen held sideways. Each is a step in a fixed list; a tap goes to the next step. The timer is for one
 * reading only, so it is not kept here, only its steps. Night has a third step, "auto": night from 21 h to 7 h.
 */
public final class Comfort {
    /** The screen's light in percent; 0 leaves it to the system. */
    public static final int[] LIGHTS = {0, 5, 15, 30, 50, 75, 100};
    /** Seconds before the page turns by itself; 0 never. */
    public static final int[] TURNS = {0, 15, 30, 45, 60, 90, 120};
    /** Minutes of the timer; 0 off. */
    public static final int[] TIMERS = {0, 10, 15, 20, 30, 45, 60};
    public static final int NIGHT_BACKGROUND = 0xFF000000;
    /** Grey, not white: less light in the eyes in the dark. */
    public static final int NIGHT_TEXT = 0xFFB4B4B4;
    public static final int NIGHT_SECONDARY = 0xFF6E6E73;
    public static final Comfort DEFAULT = new Comfort(false, false, 0, 0, false);
    /** Automatic night starts at this hour and ends at {@link #DAY_STARTS}. */
    public static final int NIGHT_STARTS = 21;
    public static final int DAY_STARTS = 7;

    public final boolean night;
    public final boolean autoNight;
    public final int light;
    public final int turn;
    public final boolean landscape;

    private Comfort(boolean night, boolean autoNight, int light, int turn, boolean landscape) {
        this.night = night;
        this.autoNight = autoNight;
        this.light = light;
        this.turn = turn;
        this.landscape = landscape;
    }

    /** Night: no, then yes, then auto, then no again. */
    public Comfort nextNight() {
        return new Comfort(!night && !autoNight, night, light, turn, landscape);
    }

    /** What is shown at {@code hour} (0 to 23): with automatic night, night from 21 h to 7 h. */
    public Comfort at(int hour) {
        boolean dark = hour >= NIGHT_STARTS || hour < DAY_STARTS;
        return new Comfort(night || autoNight && dark, autoNight, light, turn, landscape);
    }

    public Comfort withAutoNight(boolean on) {
        return new Comfort(night, on, light, turn, landscape);
    }

    public Comfort nextLight() {
        return new Comfort(night, autoNight, (light + 1) % LIGHTS.length, turn, landscape);
    }

    public Comfort nextTurn() {
        return new Comfort(night, autoNight, light, (turn + 1) % TURNS.length, landscape);
    }

    public Comfort nextLandscape() {
        return new Comfort(night, autoNight, light, turn, !landscape);
    }

    public Comfort withNight(boolean on) {
        return new Comfort(on, autoNight, light, turn, landscape);
    }

    public Comfort withLandscape(boolean on) {
        return new Comfort(night, autoNight, light, turn, on);
    }

    /** Step {@code index} of {@link #LIGHTS}; out of the list, the light stays. */
    public Comfort withLight(int index) {
        return new Comfort(night, autoNight, inRange(index, LIGHTS.length) ? index : light, turn, landscape);
    }

    /** Step {@code index} of {@link #TURNS}; out of the list, the turn stays. */
    public Comfort withTurn(int index) {
        return new Comfort(night, autoNight, light, inRange(index, TURNS.length) ? index : turn, landscape);
    }

    public static String[] lightLabels() {
        String[] labels = new String[LIGHTS.length];
        labels[0] = "Automatique";
        for (int i = 1; i < labels.length; i++) labels[i] = LIGHTS[i] + " %";
        return labels;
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

    /** For the window: 0 to 1, or -1 to leave the light to the system. */
    public float brightness() {
        return light == 0 ? -1f : LIGHTS[light] / 100f;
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

    public String lightLabel() {
        return "Lumière : " + (light == 0 ? "auto" : LIGHTS[light] + " %");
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
        return ((night ? 1 : 0) + (autoNight ? 2 : 0)) + " " + light + " " + turn + " " + (landscape ? 1 : 0);
    }

    /** Anything unreadable or out of range gives the defaults. */
    public static Comfort decode(String stored) {
        String[] f = String.valueOf(stored).split(" ");
        if (f.length != 4) return DEFAULT;
        try {
            int nights = Integer.parseInt(f[0]);
            return checked(nights, Integer.parseInt(f[1]), Integer.parseInt(f[2]), !"0".equals(f[3]));
        } catch (NumberFormatException e) {
            return DEFAULT;
        }
    }

    private static Comfort checked(int nights, int light, int turn, boolean landscape) {
        boolean valid = inRange(nights, 4) && inRange(light, LIGHTS.length) && inRange(turn, TURNS.length);
        return valid ? new Comfort((nights & 1) != 0, (nights & 2) != 0, light, turn, landscape) : DEFAULT;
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
