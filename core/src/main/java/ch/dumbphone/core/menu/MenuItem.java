package ch.dumbphone.core.menu;

import java.util.List;

/**
 * One entry of KOReader's top menu: a text (read again each time the menu is drawn), and an action or a sub-menu.
 * It may carry a check box or a radio mark, be greyed out, have a line under it, keep the menu open, do something
 * else on a long press, or explain itself on a long press. Each "with" method gives a changed copy.
 */
public final class MenuItem {
    public interface Text {
        String get();
    }

    public interface State {
        boolean on();
    }

    public interface Items {
        List<MenuItem> get();
    }

    /** KOReader's marks: an empty box or a ticked one (a tick drawn over the box); an empty or a full circle. */
    public enum Mark {
        NONE("", false, false), BOX_OFF("▢", false, false), BOX_ON("▢", true, false),
        RADIO_OFF("◯", false, true), RADIO_ON("◉", true, true);

        /** KOReader's glyph for it. */
        public final String glyph;
        /** Ticked or full. */
        public final boolean on;
        /** A circle rather than a box. */
        public final boolean round;

        Mark(String glyph, boolean on, boolean round) {
            this.glyph = glyph;
            this.on = on;
            this.round = round;
        }
    }

    /** Added to the text of an entry that opens a sub-menu. */
    public static final String SUB = " ▸";
    private static final State ALWAYS = () -> true;

    final Text text;
    final Runnable action;
    final Items sub;
    private State checked;
    private boolean radio;
    private State enabled = ALWAYS;
    private boolean separator;
    private boolean keepOpen;
    private Runnable hold;
    private String help;

    private MenuItem(Text text, Runnable action, Items sub) {
        this.text = text;
        this.action = action;
        this.sub = sub;
    }

    public static MenuItem of(String text, Runnable action) {
        return of(() -> text, action);
    }

    public static MenuItem of(Text text, Runnable action) {
        return new MenuItem(text, action, null);
    }

    public static MenuItem sub(String text, Items items) {
        return sub(() -> text, items);
    }

    public static MenuItem sub(Text text, Items items) {
        return new MenuItem(text, null, items);
    }

    private MenuItem copy() {
        MenuItem c = new MenuItem(text, action, sub);
        c.checked = checked;
        c.radio = radio;
        c.enabled = enabled;
        c.separator = separator;
        c.keepOpen = keepOpen;
        c.hold = hold;
        c.help = help;
        return c;
    }

    private interface Change {
        void apply(MenuItem copy);
    }

    private MenuItem with(Change change) {
        MenuItem c = copy();
        change.apply(c);
        return c;
    }

    /** A check box, ticked while {@code on} holds; a tap changes it and the menu stays open. */
    public MenuItem checked(State on) {
        return with(c -> c.checked = on);
    }

    /** A radio mark, full while {@code on} holds. */
    public MenuItem radio(State on) {
        return with(c -> {
            c.checked = on;
            c.radio = true;
        });
    }

    /** Greyed out, and a tap does nothing, while {@code on} does not hold. */
    public MenuItem enabled(State on) {
        return with(c -> c.enabled = on);
    }

    /** A grey line under this entry. */
    public MenuItem separator() {
        return with(c -> c.separator = true);
    }

    /** The menu stays open after the action. */
    public MenuItem keepOpen() {
        return with(c -> c.keepOpen = true);
    }

    /** What a long press does; the menu stays open. */
    public MenuItem hold(Runnable action) {
        return with(c -> c.hold = action);
    }

    /** What a long press shows, when it does nothing else. */
    public MenuItem help(String text) {
        return with(c -> c.help = text);
    }

    public String label() {
        return opensSub() ? text.get() + SUB : text.get();
    }

    /** The text alone, without the arrow of a sub-menu: for a screen that draws the arrow itself. */
    public String text() {
        return text.get();
    }

    public boolean opensSub() {
        return sub != null;
    }

    public Mark mark() {
        if (checked == null) return Mark.NONE;
        boolean on = checked.on();
        if (radio) return on ? Mark.RADIO_ON : Mark.RADIO_OFF;
        return on ? Mark.BOX_ON : Mark.BOX_OFF;
    }

    public boolean enabled() {
        return enabled.on();
    }

    public boolean separated() {
        return separator;
    }

    /** True when a tap leaves the menu open: a check box, a radio mark, or an entry asked to. */
    boolean staysOpen() {
        return checked != null || keepOpen;
    }

    /** Runs the long-press action and returns null; else the help to show, or null. */
    String held() {
        if (hold == null) return help;
        hold.run();
        return null;
    }
}
