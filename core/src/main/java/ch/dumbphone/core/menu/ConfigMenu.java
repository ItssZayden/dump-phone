package ch.dumbphone.core.menu;

import java.util.Arrays;
import java.util.List;

/**
 * KOReader's bottom menu (its "ConfigDialog"), without the drawing: a row of tabs, each a few options. An option is a
 * row of buttons, one per value ("toggle"), or a bar of steps with « - » and « + » ("buttonprogress"). A change shows
 * at once and the menu stays open. A long press on an option's name tells its current and default values.
 */
public final class ConfigMenu {
    /** Reads the step chosen. */
    public interface Value {
        int get();
    }

    /** Takes a new step. */
    public interface Change {
        void set(int step);
    }

    /** One option: its name, the names of its steps, the default step, and how to read and change it. */
    public static final class Option {
        private final String name;
        private final String[] labels;
        private final boolean progress;
        private final int fallback;
        private final Value value;
        private final Change change;

        private Option(String name, String[] labels, boolean progress, int fallback, Value value, Change change) {
            this.name = name;
            this.labels = labels;
            this.progress = progress;
            this.fallback = fallback;
            this.value = value;
            this.change = change;
        }

        /** A row of buttons, one per step, named by {@code labels}. */
        public static Option toggle(String name, String[] labels, int fallback, Value value, Change change) {
            return new Option(name, labels, false, fallback, value, change);
        }

        /** A bar of steps; {@code labels} name them for the long press. */
        public static Option progress(String name, String[] labels, int fallback, Value value, Change change) {
            return new Option(name, labels, true, fallback, value, change);
        }

        public String name() {
            return name;
        }

        public String[] labels() {
            return labels.clone();
        }

        public boolean isProgress() {
            return progress;
        }

        public int count() {
            return labels.length;
        }

        public int at() {
            return value.get();
        }

        /** Takes {@code step}; the step already taken, or one outside the list, changes nothing. */
        public void choose(int step) {
            if (step != at() && step >= 0 && step < labels.length) change.set(step);
        }

        public void less() {
            choose(at() - 1);
        }

        public void more() {
            choose(at() + 1);
        }

        /** KOReader's long press: the name, then the current and the default values. */
        public String values() {
            return name + "\n\nValeur actuelle : " + labels[at()] + "\nValeur par défaut : " + labels[fallback];
        }
    }

    /** A tab: its icon's name and its options. */
    public static final class Tab {
        final String icon;
        final List<Option> options;

        private Tab(String icon, List<Option> options) {
            this.icon = icon;
            this.options = options;
        }

        public static Tab of(String icon, Option... options) {
            return new Tab(icon, Arrays.asList(options));
        }
    }

    private final List<Tab> tabs;
    private int tab;

    /** Opens on {@code remembered}, the tab used last; on the first when it is not one of the tabs. */
    public ConfigMenu(List<Tab> tabs, int remembered) {
        this.tabs = tabs;
        this.tab = remembered < tabs.size() ? Math.max(remembered, 0) : 0;
    }

    public void show(int index) {
        tab = index;
    }

    public int tab() {
        return tab;
    }

    public int tabCount() {
        return tabs.size();
    }

    public String icon(int index) {
        return tabs.get(index).icon;
    }

    public List<Option> options() {
        return tabs.get(tab).options;
    }
}
