package ch.dumbphone.sumiflow;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.menu.MenuItem;
import ch.dumbphone.core.menu.TouchMenu;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * KOReader's top menu, drawn: the tab icons with a thick line under them, broken under the open tab; the entries of
 * the page, with their marks and grey lines; at the foot, the arrow up, « ◂ Page 1 de 2 ▸ » and the time with the
 * battery. It covers the whole screen: a tap outside the menu closes it, as do a swipe up and « up » at the top.
 */
final class TopMenu extends FrameLayout {
    interface Listener {
        /** The menu closed; {@code tab} is the tab to remember. */
        void closed(int tab);

        /** "21:45 · 87%". */
        String clock();

        /** The day and the time, for a tap on the clock. */
        String date();

        /** The page's colours now: night may have come since the last tap. */
        Colours colours();
    }

    /** Colours: background, text, and grey (lines, entries greyed out). */
    static final class Colours {
        final int background;
        final int text;
        final int grey;

        Colours(int background, int text, int grey) {
            this.background = background;
            this.text = text;
            this.grey = grey;
        }
    }

    private static final Map<Integer, Boolean> PAGE_KEYS = new HashMap<>();

    static {
        PAGE_KEYS.put(KeyEvent.KEYCODE_VOLUME_DOWN, true);
        PAGE_KEYS.put(KeyEvent.KEYCODE_VOLUME_UP, false);
    }

    static final int ITEM_DP = 46;
    /** The tab bar, the foot and the gaps, beside the entries. */
    static final int FRAME_DP = 120;

    private final TouchMenu menu;
    private Colours colours;
    private final Listener listener;
    private final LinearLayout panel;
    private final GestureDetector flings;

    TopMenu(Context context, TouchMenu menu, Listener listener) {
        super(context);
        this.menu = menu;
        this.listener = listener;
        panel = Ui.column(context);
        panel.setClickable(true); // a tap on the menu itself, between entries, does not close it
        addView(panel, new LayoutParams(-1, -2, Gravity.TOP));
        setOnClickListener(v -> close());
        flings = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                return a != null && swiped(Swipe.of(b.getX() - a.getX(), b.getY() - a.getY(), vx, vy));
            }
        });
        render();
    }

    /** How many entries fit a screen {@code heightPx} high. */
    static int fit(Context context, int heightPx) {
        return (heightPx - Ui.dp(context, FRAME_DP)) / (Ui.dp(context, ITEM_DP) + 1);
    }

    /** A swipe also ends with the finger up: that "up" must not tap the entry under it. */
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        boolean swipe = flings.onTouchEvent(event);
        if (swipe && event.getActionMasked() == MotionEvent.ACTION_UP) {
            event.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(event);
            return true;
        }
        return super.dispatchTouchEvent(event);
    }

    private boolean swiped(Swipe swipe) {
        if (swipe == Swipe.NONE) return false;
        after(menu.swipe(swipe));
        return true;
    }

    /** The back key: up one level; at the top, the menu closes. */
    void up() {
        after(menu.up());
    }

    private void after(TouchMenu.After after) {
        if (after == TouchMenu.After.CLOSE) close(); else render();
    }

    void close() {
        listener.closed(menu.remembered());
    }

    /** Draws the menu again, as KOReader does after each tap: texts and marks may have changed. */
    void render() {
        colours = listener.colours();
        panel.setBackgroundColor(colours.background);
        panel.removeAllViews();
        panel.addView(tabs(), Ui.matchWidth());
        List<MenuItem> items = menu.items();
        for (int i = 0; i < items.size(); i++) {
            panel.addView(row(items.get(i), i), new LinearLayout.LayoutParams(-1, Ui.dp(getContext(), ITEM_DP)));
            if (i < items.size() - 1) panel.addView(split(items.get(i).separated()));
        }
        panel.addView(foot(), Ui.matchWidth());
        View border = new View(getContext());
        border.setBackgroundColor(colours.text);
        panel.addView(border, new LinearLayout.LayoutParams(-1, Ui.dp(getContext(), 1.5f)));
    }

    private View tabs() {
        TabBar bar = new TabBar(getContext(), menu.tab(), colours.text);
        int pad = Ui.dp(getContext(), 5);
        bar.setPadding(0, pad, 0, pad);
        for (int i = 0; i < menu.tabCount(); i++) {
            KoIcons.IconView icon = new KoIcons.IconView(getContext(), menu.icon(i), colours.text);
            int index = i;
            icon.setOnClickListener(v -> after(menu.tapTab(index)));
            bar.addView(icon, new LinearLayout.LayoutParams(0, Ui.dp(getContext(), 34), 1f));
        }
        return bar;
    }

    /** A grey line between entries where the menu asks for one, else a thin gap. */
    private View split(boolean line) {
        View split = new View(getContext());
        if (line) split.setBackgroundColor(colours.grey);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, Ui.dp(getContext(), 1));
        int side = Ui.dp(getContext(), 10);
        size.setMargins(side, 0, side, 0);
        split.setLayoutParams(size);
        return split;
    }

    private View row(MenuItem item, int index) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        int colour = item.enabled() ? colours.text : colours.grey;
        row.addView(new MarkView(getContext(), item.mark(), colour),
                new LinearLayout.LayoutParams(Ui.dp(getContext(), 34), -1));
        TextView text = text(item.text(), 17, colour);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        if (item.opensSub()) text.setCompoundDrawables(null, null,
                KoIcons.drawable("sub", colour, Ui.dp(getContext(), 20)), null);
        text.setCompoundDrawablePadding(Ui.dp(getContext(), 2));
        row.addView(text, new LinearLayout.LayoutParams(-2, -2));
        row.setBackground(Ui.pressable(getContext()));
        row.setOnClickListener(v -> after(menu.tap(index)));
        row.setOnLongClickListener(v -> held(menu.hold(index, cut(text))));
        return row;
    }

    /** KOReader's long press: the entry's help; else, for a text cut short, the whole text. */
    private boolean held(String shown) {
        if (shown != null) info(shown);
        render();
        return true;
    }

    private static boolean cut(TextView text) {
        return text.getLayout() != null && text.getLayout().getEllipsisCount(0) > 0;
    }

    private void info(String text) {
        AlertDialog shown = new AlertDialog.Builder(getContext(), Palette.dialogTheme()).setMessage(text).show();
        shown.setCanceledOnTouchOutside(true);
    }

    /** The box (with its tick) or the circle, as KOReader shows them in front of the text; drawn, all the same size. */
    private static final class MarkView extends View {
        private final MenuItem.Mark mark;
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);

        MarkView(Context context, MenuItem.Mark mark, int colour) {
            super(context);
            this.mark = mark;
            pen.setColor(colour);
            pen.setStrokeWidth(Ui.dp(context, 1.5f));
        }

        @Override protected void onDraw(Canvas canvas) {
            float side = Ui.dp(getContext(), 14);
            canvas.translate((getWidth() - side) / 2, (getHeight() - side) / 2);
            if (mark.round) round(canvas, side / 2); else if (mark != MenuItem.Mark.NONE) box(canvas, side);
        }

        private void round(Canvas canvas, float r) {
            pen.setStyle(Paint.Style.STROKE);
            canvas.drawCircle(r, r, r, pen);
            pen.setStyle(Paint.Style.FILL);
            if (mark.on) canvas.drawCircle(r, r, r / 2, pen);
        }

        private void box(Canvas canvas, float side) {
            pen.setStyle(Paint.Style.STROKE);
            canvas.drawRect(new RectF(0, 0, side, side), pen);
            if (mark.on) canvas.drawLines(new float[] {side * 0.2f, side * 0.5f, side * 0.42f, side * 0.75f,
                    side * 0.42f, side * 0.75f, side * 0.85f, side * 0.2f}, pen);
        }
    }

    /** The arrow up on the left, the pages in the middle, the time and the battery on the right. */
    private View foot() {
        LinearLayout foot = new LinearLayout(getContext());
        foot.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(getContext(), 4);
        foot.setPadding(0, pad, Ui.dp(getContext(), 10), pad);
        KoIcons.IconView up = icon("chevron.up", true, v -> up());
        LinearLayout left = new LinearLayout(getContext());
        left.addView(up, new LinearLayout.LayoutParams(Ui.dp(getContext(), 56), Ui.dp(getContext(), 34)));
        foot.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        foot.addView(pages(), new LinearLayout.LayoutParams(-2, -2));
        TextView clock = text(listener.clock(), 14, colours.text);
        clock.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        clock.setOnClickListener(v -> info(listener.date()));
        foot.addView(clock, new LinearLayout.LayoutParams(0, Ui.dp(getContext(), 34), 1f));
        return foot;
    }

    private View pages() {
        LinearLayout pages = new LinearLayout(getContext());
        pages.setGravity(Gravity.CENTER_VERTICAL);
        if (menu.pages() < 2) return pages;
        View previous = icon("chevron.left", menu.hasPrevious(), v -> turn(false));
        previous.setOnLongClickListener(v -> first(true));
        View next = icon("chevron.right", menu.hasNext(), v -> turn(true));
        next.setOnLongClickListener(v -> first(false));
        int side = Ui.dp(getContext(), 30);
        pages.addView(previous, new LinearLayout.LayoutParams(side, side));
        pages.addView(text(menu.pageInfo(), 14, colours.text));
        pages.addView(next, new LinearLayout.LayoutParams(side, side));
        return pages;
    }

    /** The volume keys turn the menu's pages, as the page keys do in KOReader; false for another key. */
    boolean key(int code) {
        Boolean forward = PAGE_KEYS.get(code);
        if (forward != null) turn(forward);
        return forward != null;
    }

    /** In the phone's own font, as KOReader uses its own for the menu. */
    private TextView text(String value, float size, int colour) {
        TextView text = Ui.text(getContext(), value, size, Font.REGULAR, colour);
        text.setTypeface(Typeface.DEFAULT);
        return text;
    }

    private void turn(boolean forward) {
        if (forward) menu.nextPage(); else menu.previousPage();
        render();
    }

    /** A long press on an arrow goes to the first or the last page. */
    private boolean first(boolean first) {
        if (first) menu.firstPage(); else menu.lastPage();
        render();
        return true;
    }

    /** An arrow; greyed and still when it leads nowhere. */
    private KoIcons.IconView icon(String name, boolean enabled, View.OnClickListener action) {
        KoIcons.IconView icon = new KoIcons.IconView(getContext(), name, enabled ? colours.text : colours.grey);
        icon.setEnabled(enabled);
        icon.setOnClickListener(action);
        return icon;
    }

    /** The row of tab icons, with KOReader's line: thick under the row, open under the tab shown, with its sides. */
    private static final class TabBar extends LinearLayout {
        private final int open;
        private final Paint line = new Paint();

        TabBar(Context context, int open, int colour) {
            super(context);
            this.open = open;
            setWillNotDraw(false);
            line.setColor(colour);
            line.setStrokeWidth(Ui.dp(context, 2));
        }

        @Override protected void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            View tab = getChildAt(open);
            if (tab == null) return;
            float bottom = getHeight() - line.getStrokeWidth() / 2;
            float inset = tab.getWidth() * 0.1f;
            float left = tab.getLeft() + inset;
            float right = tab.getRight() - inset;
            canvas.drawLine(0, bottom, left, bottom, line);
            canvas.drawLine(right, bottom, getWidth(), bottom, line);
            canvas.drawLine(left, tab.getTop(), left, bottom, line);
            canvas.drawLine(right, tab.getTop(), right, bottom, line);
        }
    }
}
