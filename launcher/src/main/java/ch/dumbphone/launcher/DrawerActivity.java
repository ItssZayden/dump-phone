package ch.dumbphone.launcher;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.launcher.AppEntry;
import ch.dumbphone.core.launcher.AppSearch;
import ch.dumbphone.core.launcher.FirstRun;
import ch.dumbphone.core.launcher.DrawerAction;
import ch.dumbphone.core.launcher.HomeLayout;
import ch.dumbphone.core.launcher.Pins;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.Tabs;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.util.List;

/** A search field and two chips: the visible apps in alphabetical order, and the hidden ones. */
public class DrawerActivity extends ThemedActivity {
    private static final int VISIBLE = 0;

    private Store store;
    private Tabs tabs;
    /** The rows under the tabs; rebuilt on every refresh. */
    private LinearLayout list;
    private ScrollView scroll;
    private EditText search;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        exitWith(Slides.STAY, Slides.DOWN);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(header(), Ui.matchWidth());
        page.addView(searchField(), Ui.matchWidth());
        page.addView(Ui.gap(this, 12));
        tabs = Tabs.of(this, this::refresh, "Apps", "Masquées");
        page.addView(tabs, Ui.matchWidth());
        page.addView(Ui.gap(this, 8));
        list = Ui.column(this);
        page.addView(list, Ui.matchWidth());
        scroll = (ScrollView) page.getParent();
    }

    @Override protected void onShow() {
        refresh();
    }

    /** Apps sit above home: pulling down from the top of the list goes back. */
    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(scroll.getScrollY() == 0 ? swipe : Swipe.NONE, Swipe.DOWN);
    }

    private void refresh() {
        list.removeAllViews();
        HomeLayout layout = Apps.layout(this, store);
        tabs.label(0, AppSearch.chip("Apps", layout.drawer().size()));
        tabs.label(1, AppSearch.chip("Masquées", layout.hidden().size()));
        String query = search.getText().toString();
        if (tabs.selected() == VISIBLE) visibleRows(AppSearch.filter(layout.drawer(), query));
        else hiddenRows(AppSearch.filter(layout.hidden(), query));
    }

    /** Filters the list as the user types. */
    private View searchField() {
        search = Ui.searchField(this, "Rechercher", "", text -> refresh());
        return search;
    }

    private View header() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(Ui.largeTitle(this, "Apps"), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView settings = Ui.chip(this, "Réglages", false);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(DrawerActivity.this, SettingsActivity.class));
            }
        });
        header.addView(settings);
        return header;
    }

    private void visibleRows(List<AppEntry> apps) {
        List<String> pins = store.pins();
        for (AppEntry app : apps) row(app, Palette.LABEL, false, pins.contains(app.key()));
    }

    private void hiddenRows(List<AppEntry> hidden) {
        for (AppEntry app : hidden) row(app, Palette.SECONDARY, true, false);
    }

    /** Adds a row that opens the app on tap and offers actions on long press: letter tile, name, badges. */
    private void row(final AppEntry app, int color, final boolean hidden, boolean pinned) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        row.setBackground(Ui.pressable(this));
        row.addView(Ui.letterTile(this, app.label, pinned));
        TextView name = Ui.text(this, app.label, 16, Font.REGULAR, color);
        name.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 8), 0);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        if (FirstRun.isSlowed(app.packageName)) row.addView(Ui.badge(this, "pause " + Apps.PAUSE_SECONDS + " s"));
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Apps.open(DrawerActivity.this, app);
            }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                showActions(app, hidden);
                return true;
            }
        });
        list.addView(row, Ui.matchWidth());
    }

    private void showActions(final AppEntry app, final boolean hidden) {
        final boolean pinned = store.pins().contains(app.key());
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle(app.label)
                .setItems(DrawerAction.labels(hidden, pinned), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        warnIfFull(app);
                        DrawerAction.at(hidden, pinned, which).apply(store, app.key());
                        refresh();
                    }
                })
                .show();
    }

    private void warnIfFull(AppEntry app) {
        if (Pins.wouldOverflow(store.pins(), app.key())) {
            Toast.makeText(this, "5 apps au maximum sur l'accueil", Toast.LENGTH_SHORT).show();
        }
    }

}
