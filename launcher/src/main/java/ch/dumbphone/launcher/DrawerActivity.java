package ch.dumbphone.launcher;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.launcher.AppEntry;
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

/** Two tabs: the visible apps in alphabetical order, and the hidden ones. */
public class DrawerActivity extends ThemedActivity {
    private static final int VISIBLE = 0;

    private Store store;
    private Tabs tabs;
    /** The rows under the tabs; rebuilt on every refresh. */
    private LinearLayout list;
    private ScrollView scroll;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        exitWith(Slides.STAY, Slides.DOWN);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(header(), Ui.matchWidth());
        tabs = Tabs.of(this, this::refresh, "Apps", "Masquées");
        page.addView(tabs, Ui.matchWidth());
        page.addView(Ui.gap(this, 10));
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
        if (tabs.selected() == VISIBLE) visibleRows(layout); else hiddenRows(layout.hidden());
    }

    private View header() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(Ui.largeTitle(this, "Apps"), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView settings = Ui.text(this, "Réglages", 17, Font.REGULAR, Palette.ACCENT);
        settings.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), 0, Ui.dp(this, 10));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(DrawerActivity.this, SettingsActivity.class));
            }
        });
        header.addView(settings);
        return header;
    }

    private void visibleRows(HomeLayout layout) {
        List<String> pins = store.pins();
        for (AppEntry app : layout.drawer()) {
            TextView row = row(app, Palette.LABEL, false);
            markIfPinned(row, pins.contains(app.key()));
        }
    }

    private void hiddenRows(List<AppEntry> hidden) {
        for (AppEntry app : hidden) row(app, Palette.SECONDARY, true);
    }

    /** Adds a row that opens the app on tap and offers actions on long press. */
    private TextView row(final AppEntry app, int color, final boolean hidden) {
        TextView row = Ui.text(this, app.label, 19, Font.REGULAR, color);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 13), Ui.dp(this, 4), Ui.dp(this, 13));
        row.setBackground(Ui.pressable(this));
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
        return row;
    }

    /** A small red dot at the end of the row marks a pinned app. */
    private void markIfPinned(TextView row, boolean pinned) {
        if (!pinned) return;
        int size = Ui.dp(this, 7);
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Palette.ACCENT);
        dot.setSize(size, size);
        row.setCompoundDrawablesWithIntrinsicBounds(null, null, dot, null);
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
