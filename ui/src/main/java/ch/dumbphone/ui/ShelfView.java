package ch.dumbphone.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.shelf.Grouping;
import ch.dumbphone.core.shelf.ShelfGroup;
import ch.dumbphone.core.shelf.ShelfItem;
import ch.dumbphone.core.shelf.Shelving;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A shelf filed so that a book is found without showing them all: the few being read on top (the last opened
 * as a large card), then the rest in folded groups, by state, author or collection (the choice is kept). A tap on a group
 * unfolds its books as short lines.
 */
public final class ShelfView {
    /** What a shelf's owner does for it. */
    public interface Host {
        void open(ShelfItem item);

        /** A short note about the book, such as its length; "" for none. */
        String note(ShelfItem item);
    }

    private static final int ON_TOP = 3;
    /** The groups left unfolded, per shelf, so coming back from a book finds the list as it was. */
    private static final Map<String, Set<String>> UNFOLDED = new HashMap<>();

    private final Activity activity;
    private final LinearLayout content;
    private final String name;
    private final Host host;
    private final SharedPreferences prefs;
    private LinearLayout groups;
    private List<ShelfItem> items;
    private List<ShelfItem> top;

    /** {@code name} tells the shelves apart: each keeps its own grouping and unfolded groups. */
    public ShelfView(Activity activity, LinearLayout content, String name, Host host) {
        this.activity = activity;
        this.content = content;
        this.name = name;
        this.host = host;
        this.prefs = activity.getSharedPreferences("shelves", Activity.MODE_PRIVATE);
        if (!UNFOLDED.containsKey(name)) UNFOLDED.put(name, new HashSet<String>());
    }

    /** {@code recentKeys}: the books opened last, the latest first. */
    public void show(List<ShelfItem> shelf, List<String> recentKeys) {
        items = shelf;
        top = Shelving.current(shelf, recentKeys, ON_TOP);
        if (!top.isEmpty()) addTop();
        content.addView(Ui.gap(activity, 18));
        addChooser();
    }

    private static String[] labels() {
        Grouping[] all = Grouping.values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) labels[i] = all[i].label;
        return labels;
    }

    /** The book opened last as a large card, the others being read as short lines. */
    private void addTop() {
        content.addView(Ui.caption(activity, "En cours"));
        addCard(top.get(0));
        content.addView(Ui.gap(activity, 4));
        for (ShelfItem item : top.subList(1, top.size())) content.addView(row(item, Grouping.STATE), Ui.matchWidth());
    }

    private void addCard(final ShelfItem item) {
        content.addView(Ui.gap(activity, 8));
        content.addView(ShelfCard.make(activity, item.author, item.title, item.progress, host.note(item),
                Shelving.percent(item), v -> host.open(item)), Ui.matchWidth());
    }

    private void addChooser() {
        final Tabs[] chooser = new Tabs[1];
        chooser[0] = Tabs.of(activity, () -> regroup(Grouping.values()[chooser[0].selected()]), labels());
        chooser[0].select(grouping().ordinal());
        content.addView(chooser[0], Ui.matchWidth());
        content.addView(Ui.gap(activity, 10));
        groups = Ui.column(activity);
        content.addView(groups, Ui.matchWidth());
        renderGroups();
    }

    private Grouping grouping() {
        return Grouping.decode(prefs.getString(name, null));
    }

    private void regroup(Grouping chosen) {
        prefs.edit().putString(name, chosen.name()).apply();
        renderGroups();
    }

    private void renderGroups() {
        groups.removeAllViews();
        for (ShelfGroup group : Shelving.groups(items, grouping(), top)) addGroup(group);
    }

    private void addGroup(final ShelfGroup group) {
        final boolean unfolded = UNFOLDED.get(name).contains(group.label);
        TextView header = Ui.text(activity, (unfolded ? "⌄  " : "›  ") + group.header(), 17, Font.MEDIUM, Palette.LABEL);
        int pad = Ui.dp(activity, 16);
        header.setPadding(pad, pad, pad, pad);
        header.setBackground(Ui.card(activity));
        header.setOnClickListener(v -> fold(group.label, unfolded));
        groups.addView(header, Ui.matchWidth());
        if (unfolded) addRows(group);
        groups.addView(Ui.gap(activity, 8));
    }

    private void fold(String label, boolean wasUnfolded) {
        if (wasUnfolded) UNFOLDED.get(name).remove(label); else UNFOLDED.get(name).add(label);
        renderGroups();
    }

    private void addRows(ShelfGroup group) {
        for (ShelfItem item : group.items) groups.addView(row(item, grouping()), Ui.matchWidth());
    }

    /** A book as a short line: its title, then its author and how far it is. */
    private View row(final ShelfItem item, Grouping by) {
        LinearLayout row = Ui.column(activity);
        int pad = Ui.dp(activity, 16);
        row.setPadding(pad, Ui.dp(activity, 12), pad, Ui.dp(activity, 12));
        row.setBackground(Ui.pressable(activity));
        row.addView(Ui.text(activity, item.title, 17, Font.REGULAR, Palette.LABEL));
        row.addView(Ui.gap(activity, 4));
        row.addView(Ui.text(activity, Shelving.rowNote(item, host.note(item), by), 13, Font.REGULAR, Palette.SECONDARY));
        row.setOnClickListener(v -> host.open(item));
        return row;
    }
}
