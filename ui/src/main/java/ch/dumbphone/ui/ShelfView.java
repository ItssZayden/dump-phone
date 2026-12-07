package ch.dumbphone.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.view.View;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.shelf.Grouping;
import ch.dumbphone.core.shelf.ShelfGroup;
import ch.dumbphone.core.shelf.ShelfItem;
import ch.dumbphone.core.shelf.ShelfState;
import ch.dumbphone.core.shelf.Shelving;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A shelf filed so that a book is found without showing them all: folded groups, by state, author or collection
 * (the choice is kept). A tap on a group unfolds its books, each as a card with how far it is. The group of
 * books being read starts unfolded, the last opened first. A field on top finds a book by its title or author:
 * while it holds text, the books found replace the groups. A long press on a card can open a menu for the book.
 */
public final class ShelfView {
    /** What a shelf's owner does for it. */
    public interface Host {
        void open(ShelfItem item);

        /** A short note about the book, such as its length; "" for none. */
        String note(ShelfItem item);
    }

    /** What a long press on a card does, such as a menu for the book. */
    public interface Hold {
        void held(ShelfItem item);
    }

    /** The groups left unfolded, per shelf, so coming back from a book finds the list as it was. */
    private static final Map<String, Set<String>> UNFOLDED = new HashMap<>();

    private final Activity activity;
    private final LinearLayout content;
    private final String name;
    private final Host host;
    private final SharedPreferences prefs;
    private LinearLayout groups;
    private List<ShelfItem> items;
    private List<String> recent;
    private String[] labels = labels();
    private Hold hold = item -> { };
    /** What the search field holds; kept per shelf, as the unfolded groups. */
    private static final Map<String, String> QUERIES = new HashMap<>();

    /** {@code name} tells the shelves apart: each keeps its own grouping and unfolded groups. */
    public ShelfView(Activity activity, LinearLayout content, String name, Host host) {
        this.activity = activity;
        this.content = content;
        this.name = name;
        this.host = host;
        this.prefs = activity.getSharedPreferences("shelves", Activity.MODE_PRIVATE);
        if (!UNFOLDED.containsKey(name)) UNFOLDED.put(name, new HashSet<>(Collections.singleton(ShelfState.READING.label)));
    }

    /** The names of the three groupings, for a shelf that calls them otherwise, as « Série » for manga. */
    public ShelfView named(String... names) {
        labels = names;
        return this;
    }

    public ShelfView onHold(Hold action) {
        hold = action;
        return this;
    }

    /** {@code recentKeys}: the books opened last, the latest first. */
    public void show(List<ShelfItem> shelf, List<String> recentKeys) {
        items = shelf;
        recent = recentKeys;
        addChooser();
    }

    private static String[] labels() {
        Grouping[] all = Grouping.values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) labels[i] = all[i].label;
        return labels;
    }

    private void addChooser() {
        content.addView(searchField(), Ui.matchWidth());
        content.addView(Ui.gap(activity, 10));
        final Tabs[] chooser = new Tabs[1];
        chooser[0] = Tabs.of(activity, () -> regroup(Grouping.values()[chooser[0].selected()]), labels);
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

    private EditText searchField() {
        EditText field = new EditText(activity);
        field.setHint("Chercher un titre ou un auteur");
        field.setSingleLine(true);
        field.setTextColor(Palette.LABEL);
        field.setHintTextColor(Palette.SECONDARY);
        field.setText(query());
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {}

            @Override public void afterTextChanged(Editable typed) {
                QUERIES.put(name, typed.toString());
                renderGroups();
            }
        });
        return field;
    }

    private String query() {
        String query = QUERIES.get(name);
        return query == null ? "" : query;
    }

    private void renderGroups() {
        groups.removeAllViews();
        if (query().trim().isEmpty()) {
            for (ShelfGroup group : Shelving.groups(items, grouping(), recent)) addGroup(group);
        } else {
            showFound(Shelving.search(items, query()));
        }
    }

    /** The books found, all as cards, under how many there are. */
    private void showFound(List<ShelfItem> found) {
        groups.addView(Ui.text(activity, Shelving.foundLabel(found.size()), 15, Font.REGULAR, Palette.SECONDARY), Ui.matchWidth());
        for (ShelfItem item : found) {
            groups.addView(Ui.gap(activity, 8));
            groups.addView(card(item), Ui.matchWidth());
        }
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
        for (ShelfItem item : group.items) {
            groups.addView(Ui.gap(activity, 8));
            groups.addView(card(item), Ui.matchWidth());
        }
    }

    /** A book as a card: its author, its title, how far it is, the owner's note and the percent read. */
    private View card(final ShelfItem item) {
        View card = ShelfCard.make(activity, item.author, item.title, item.progress, host.note(item),
                Shelving.percent(item), v -> host.open(item));
        card.setOnLongClickListener(v -> {
            hold.held(item);
            return true;
        });
        return card;
    }
}
