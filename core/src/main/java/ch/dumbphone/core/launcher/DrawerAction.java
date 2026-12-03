package ch.dumbphone.core.launcher;

/** What a long press on an app in the drawer can do. */
public enum DrawerAction {
    PIN("Épingler à l'accueil") {
        @Override public void apply(Target store, String key) {
            store.togglePin(key);
        }
    },
    UNPIN("Retirer de l'accueil") {
        @Override public void apply(Target store, String key) {
            store.togglePin(key);
        }
    },
    HIDE("Masquer") {
        @Override public void apply(Target store, String key) {
            store.setHidden(key, true);
        }
    },
    SHOW("Afficher") {
        @Override public void apply(Target store, String key) {
            store.setHidden(key, false);
        }
    };

    /** Where the launcher keeps pins and hidden apps. */
    public interface Target {
        void setHidden(String key, boolean hide);

        void togglePin(String key);
    }

    public final String label;

    DrawerAction(String label) {
        this.label = label;
    }

    public abstract void apply(Target store, String key);

    private static DrawerAction[] offered(boolean hidden, boolean pinned) {
        if (hidden) return new DrawerAction[] {SHOW};
        return new DrawerAction[] {pinned ? UNPIN : PIN, HIDE};
    }

    public static String[] labels(boolean hidden, boolean pinned) {
        DrawerAction[] actions = offered(hidden, pinned);
        String[] labels = new String[actions.length];
        for (int i = 0; i < actions.length; i++) labels[i] = actions[i].label;
        return labels;
    }

    /** The action behind the {@code which}-th label of {@link #labels}. */
    public static DrawerAction at(boolean hidden, boolean pinned, int which) {
        return offered(hidden, pinned)[which];
    }
}
