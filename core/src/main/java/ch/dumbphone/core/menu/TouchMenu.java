package ch.dumbphone.core.menu;

import ch.dumbphone.core.launcher.Swipe;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * KOReader's top menu (its "TouchMenu"), without the drawing: a row of tabs, each a list of entries cut in pages of
 * at most {@value #MOST_PER_PAGE}; entries open sub-menus, and « up » comes back to the page of the entry left. The
 * tab used last is remembered, except for a tab that only acts (the file browser). Swipes: left and right turn the
 * pages in a loop, up closes, down comes back up but never closes.
 */
public final class TouchMenu {
    public static final int MOST_PER_PAGE = 10;

    /** What the screen does after a gesture: keep the menu open, or close it. */
    public enum After {
        STAY, CLOSE
    }

    /** A tab: its icon's name, and its entries; or an action instead of entries. */
    public static final class Tab {
        final String icon;
        final MenuItem.Items items;
        final Runnable action;

        private Tab(String icon, MenuItem.Items items, Runnable action) {
            this.icon = icon;
            this.items = items;
            this.action = action;
        }

        public static Tab of(String icon, MenuItem.Items items) {
            return new Tab(icon, items, null);
        }

        public static Tab action(String icon, Runnable action) {
            return new Tab(icon, null, action);
        }
    }

    /** A level left for a sub-menu: its entries, and which of them opened the sub-menu. */
    private static final class Level {
        final List<MenuItem> items;
        final int opened;

        Level(List<MenuItem> items, int opened) {
            this.items = items;
            this.opened = opened;
        }
    }

    private final List<Tab> tabs;
    private final int perPage;
    private final Deque<Level> above = new ArrayDeque<>();
    private int remembered;
    private int tab;
    private List<MenuItem> items;
    private int page = 1;

    /** {@code fit} entries fit the screen's height; {@code remembered} is the tab used last. */
    public TouchMenu(List<Tab> tabs, int fit, int remembered) {
        this.tabs = tabs;
        this.perPage = Math.max(1, Math.min(fit, MOST_PER_PAGE));
        this.remembered = remembered;
    }

    /** Opens {@code index} at its top, and remembers it. */
    public void show(int index) {
        tab = index;
        remembered = index;
        above.clear();
        items = tabs.get(index).items.get();
        page = 1;
    }

    /** A tap on a tab's icon: the action of an acting tab, or that tab from its top (even the one open). */
    public After tapTab(int index) {
        Runnable action = tabs.get(index).action;
        if (action == null) {
            show(index);
            return After.STAY;
        }
        action.run();
        return After.CLOSE;
    }

    public int tab() {
        return tab;
    }

    public int remembered() {
        return remembered;
    }

    public int tabCount() {
        return tabs.size();
    }

    public String icon(int index) {
        return tabs.get(index).icon;
    }

    /** How deep in sub-menus; 0 at a tab's top. */
    public int depth() {
        return above.size();
    }

    /** The entries of the page shown. */
    public List<MenuItem> items() {
        int from = (page - 1) * perPage;
        return items.subList(from, Math.min(items.size(), from + perPage));
    }

    public int page() {
        return page;
    }

    public int pages() {
        return Math.max(1, (items.size() + perPage - 1) / perPage);
    }

    /** "Page 1 de 3"; nothing when all entries fit one page. */
    public String pageInfo() {
        return pages() > 1 ? String.format(Locale.ROOT, "Page %d de %d", page, pages()) : "";
    }

    public boolean hasPrevious() {
        return page > 1;
    }

    public boolean hasNext() {
        return page < pages();
    }

    public void nextPage() {
        goTo(page + 1);
    }

    public void previousPage() {
        goTo(page - 1);
    }

    public void firstPage() {
        goTo(1);
    }

    public void lastPage() {
        goTo(pages());
    }

    /** Past the last page comes the first, before the first the last. */
    private void goTo(int to) {
        if (to > pages()) page = 1;
        else page = to < 1 ? pages() : to;
    }

    /** A tap on the entry at {@code onPage} of the page shown. */
    public After tap(int onPage) {
        MenuItem item = items().get(onPage);
        if (!item.enabled()) return After.STAY;
        if (item.sub != null) return open(item, onPage);
        item.action.run();
        return item.staysOpen() ? After.STAY : After.CLOSE;
    }

    private After open(MenuItem item, int onPage) {
        List<MenuItem> next = item.sub.get();
        if (next.isEmpty()) return After.STAY;
        above.push(new Level(items, (page - 1) * perPage + onPage));
        items = next;
        page = 1;
        return After.STAY;
    }

    /** A long press: the entry's own action, run; else its help, to show; else null. */
    public String hold(int onPage) {
        return items().get(onPage).held();
    }

    /** As {@link #hold(int)}; with nothing else to show, the whole text of an entry {@code cut} short. */
    public String hold(int onPage, boolean cut) {
        String help = hold(onPage);
        if (help != null || !cut) return help;
        return items().get(onPage).label();
    }

    /** Back to the page of the entry that opened this sub-menu; at a tab's top, the menu closes. */
    public After up() {
        Level level = above.poll();
        if (level == null) return After.CLOSE;
        items = level.items;
        page = level.opened / perPage + 1;
        return After.STAY;
    }

    public After swipe(Swipe swipe) {
        switch (swipe) {
            case LEFT: nextPage(); return After.STAY;
            case RIGHT: previousPage(); return After.STAY;
            case UP: return After.CLOSE;
            case DOWN: up(); return After.STAY;
            default: return After.STAY;
        }
    }
}
