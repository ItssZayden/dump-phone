package ch.dumbphone.sumiflow;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.reader.MangaLook;
import ch.dumbphone.core.reader.MangaMode;
import ch.dumbphone.core.reader.MangaPosition;
import ch.dumbphone.core.reader.PageSlider;
import ch.dumbphone.core.reader.ReadingLog;
import ch.dumbphone.core.reader.TapZone;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a manga series, or an EPUB of scans, full screen, as Google Play Books does: page by page, from right to left
 * unless the EPUB says otherwise (tap the sides or swipe; double tap or pinch to zoom, then drag), or as one long
 * vertical strip. The mode is kept per series. A tap in the middle shows the bars: title, menu and a page slider.
 */
public class MangaActivity extends ReaderActivity {
    static final String EXTRA_SERIES = "series";

    /** In the vertical strip, the volume keys scroll down or up by most of a screen. */
    private static final Map<Integer, Integer> STRIP_KEYS = new HashMap<>();

    static {
        STRIP_KEYS.put(KeyEvent.KEYCODE_VOLUME_DOWN, 1);
        STRIP_KEYS.put(KeyEvent.KEYCODE_VOLUME_UP, -1);
    }

    private List<File> chapters;
    private MangaLook look;
    private final PageAhead ahead = new PageAhead();
    /** The way the reader last turned: blank pages are passed over that way, the page ahead is decoded that way. */
    private int step = 1;
    private MangaMode mode;
    private PageSource source;
    private MangaPosition at = new MangaPosition(0, 0);
    private int count;
    private FrameLayout holder;
    /** Kept while scrolling, off screen. */
    private MangaPageView pageView;
    private TextView indicator;
    private MangaBars bars;
    /** The strip shown while scrolling; null in pages. */
    private ListView scroller;
    /** The strip being measured; another one, or a switch to pages, makes it stale. */
    private Object stripWanted;
    private File series;
    /** From the open chapter: manga turn from right to left, unless an EPUB says otherwise. */
    private boolean rightToLeft = true;

    public static void open(Context context, File series) {
        context.startActivity(new Intent(context, MangaActivity.class).putExtra(EXTRA_SERIES, series.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        store = new ReaderStore(this);
        series = new File(getIntent().getStringExtra(EXTRA_SERIES));
        key = keyOf(series);
        chapters = Shelf.chapters(series);
        mode = store.mode(key);
        look = store.mangaLook();
        pageView = new MangaPageView(this, (x, width) -> controls.tap(TapZone.of(x, width, rightToLeft)));
        pageView.night(look.night);
        pageView.turnsZoomed(look.keepZoom);
        bars = new MangaBars(this, this::finish, this::more, this::slideTo);
        holder = new FrameLayout(this);
        setContentView(holder);
        SumiFiles.append(SumiFiles.log(), ReadingLog.bookLine(key, Shelf.displayName(series), "Manga"));
        openChapter(MangaPosition.resume(store.position(key)));
    }

    /** An EPUB keeps its place under its name, as on the books' shelf; a series under "manga:". */
    private static String keyOf(File series) {
        return Shelf.isEpub(series) ? series.getName() : "manga:" + series.getName();
    }

    private void openChapter(final MangaPosition target) {
        SumiFiles.close(source);
        source = null;
        stripWanted = null;
        Async.load(() -> sourceOrNull(target.chapter), opened -> chapterOpened(opened, target));
    }

    private PageSource sourceOrNull(int chapter) {
        try {
            return PageSource.of(chapters.get(Math.min(chapter, chapters.size() - 1)));
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
    }

    private void chapterOpened(PageSource opened, MangaPosition target) {
        if (isEmpty(opened)) {
            toast("Ce chapitre ne peut pas être ouvert");
            finish();
            return;
        }
        source = opened;
        count = opened.pages.size();
        rightToLeft = opened.rightToLeft;
        bars.chapter(opened.title, count, rightToLeft);
        at = new MangaPosition(Math.min(target.chapter, chapters.size() - 1), target.pageIn(count));
        showMode();
    }

    private static boolean isEmpty(PageSource opened) {
        return opened == null || opened.pages.isEmpty();
    }

    private void showMode() {
        holder.removeAllViews();
        stripWanted = null;
        if (mode == MangaMode.PAGES) showPages(); else showStrip();
        bars.attach(holder);
    }

    private void showPages() {
        holder.addView(pageView, new FrameLayout.LayoutParams(-1, -1));
        indicator = PageBadge.add(this, holder);
        showPage(at.page);
    }

    private void showPage(int index) {
        moveTo(index);
        indicator.setText(PageSlider.label(index, count) + chapterLabel());
        bars.at(index);
        final MangaPosition wanted = at;
        PagePicture ready = ahead.take(pageKey(index));
        if (ready != null) decoded(wanted, ready); else Async.load(() -> picture(wanted.page), page -> decoded(wanted, page));
    }

    /** What tells one decoded page from another: the chapter, the page and whether its margins are cut. */
    private String pageKey(int index) {
        return System.identityHashCode(source) + ":" + index + ":" + look.crop;
    }

    private PagePicture picture(int index) {
        return PagePicture.load(source, index, 2 * screenWidth(), look.crop);
    }

    /** A series of several chapters says which one is open; a lone CBZ or EPUB does not. */
    private String chapterLabel() {
        return chapters.size() > 1 ? "  ·  chapitre " + (at.chapter + 1) + " sur " + chapters.size() : "";
    }

    /** A page that arrives after the reader moved on is dropped. */
    private void decoded(MangaPosition wanted, PagePicture page) {
        if (wanted == at) shown(page);
    }

    /** A blank page is passed over the way the reader goes, when asked; the page after it is decoded ahead. */
    private void shown(PagePicture page) {
        if (page.skipped(look.skipBlank)) go(step > 0 ? at.next(count, chapters.size()) : at.previous());
        else draw(page);
    }

    private void draw(PagePicture page) {
        pageView.show(page.bitmap, look.keepZoom);
        final int next = Math.max(0, Math.min(count - 1, at.page + step));
        if (next != at.page) ahead.load(pageKey(next), () -> picture(next));
    }

    /** The page shown changes: the time on the last one is logged, the new place is saved. */
    private void moveTo(int index) {
        logReading();
        at = new MangaPosition(at.chapter, index);
        store.savePosition(key, at.encode(), at.progress(count, chapters.size()));
    }

    /** Where the slider was let go. */
    private void slideTo(int page) {
        if (mode == MangaMode.PAGES) showPage(page); else scroller.setSelection(page);
    }

    private void showStrip() {
        final PageSource strip = source;
        final int width = screenWidth();
        final Object wanted = new Object();
        stripWanted = wanted;
        Async.load(() -> heights(strip, width), heights -> stripMeasured(wanted, strip, width, heights));
    }

    private static int[] heights(PageSource strip, int width) {
        int[] heights = new int[strip.pages.size()];
        for (int i = 0; i < heights.length; i++) heights[i] = PageDecoder.heightAt(strip, i, width);
        return heights;
    }

    /** A strip measured after the reader moved on (other chapter, back to pages) is dropped. */
    private void stripMeasured(Object wanted, PageSource strip, int width, int[] heights) {
        if (wanted != stripWanted) return;
        ListView list = new ListView(this);
        scroller = list;
        list.setDivider(null);
        list.addFooterView(stripEnd(), null, false);
        list.setAdapter(new ScrollPages(this, strip, width, heights, look.night));
        list.setBackgroundColor(look.night ? 0xff000000 : 0);
        list.setSelection(at.page);
        list.setOnItemClickListener((parent, view, position, id) -> menu());
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView view, int state) {
                // only the first page in view matters
            }

            @Override public void onScroll(AbsListView view, int first, int visible, int total) {
                scrolledTo(Math.min(first, count - 1));
            }
        });
        holder.addView(list, new FrameLayout.LayoutParams(-1, -1));
        bars.attach(holder);
    }

    private void scrolledTo(int first) {
        if (first != at.page) moveTo(first);
        bars.at(first);
    }

    /** Under the last page: on to the next chapter, or the end of the series. */
    private View stripEnd() {
        boolean more = at.chapter + 1 < chapters.size();
        TextView end = Ui.text(this, more ? "Chapitre suivant  ›" : "Fin de la série", 17, Font.MEDIUM, Palette.ACCENT);
        end.setGravity(Gravity.CENTER);
        int pad = Ui.dp(this, 28);
        end.setPadding(pad, pad, pad, pad);
        end.setOnClickListener(v -> openChapter(new MangaPosition(at.chapter + 1, 0)));
        end.setClickable(more);
        return end;
    }

    private int screenWidth() {
        return getResources().getDisplayMetrics().widthPixels;
    }

    @Override protected void next() {
        step = 1;
        go(at.next(count, chapters.size()));
    }

    @Override protected void previous() {
        step = -1;
        go(at.previous());
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        return ownKey(code) || super.onKeyDown(code, event);
    }

    /**
     * In the strip, a volume key scrolls by most of a screen; on a zoomed page with the zoom kept, it turns the page.
     * Otherwise it turns the page as before.
     */
    private boolean ownKey(int code) {
        Integer way = STRIP_KEYS.get(code);
        return way != null && (inStrip() ? scrolled(way) : turnedZoomed(way));
    }

    private boolean scrolled(int way) {
        scroller.smoothScrollBy(way * holder.getHeight() * 85 / 100, 250);
        return true;
    }

    private boolean turnedZoomed(int way) {
        boolean turns = look.keepZoom && pageView.isZoomed();
        if (turns) turn(way);
        return turns;
    }

    private void turn(int way) {
        if (way > 0) next(); else previous();
    }

    private boolean inStrip() {
        return scroller != null && scroller.getParent() != null;
    }

    private void go(MangaPosition target) {
        if (target != null) goTo(target);
    }

    private void goTo(MangaPosition target) {
        if (target.chapter == at.chapter) showPage(target.page); else openChapter(target);
    }

    /** As in Google Play Books, a tap in the middle shows the bars, or hides them. */
    @Override protected void menu() {
        bars.toggle();
    }

    private void more() {
        BookDialogs.menu(this, new String[] {"Lire en : " + mode.other().label, "Réglages de lecture", "Chapitres",
                "Éclairage", "Statistiques", "Exporter en CBZ", "Fermer"}, this::switchMode, this::chooseLook,
                this::chooseChapter, this::chooseLight, this::showStats, this::exportCbz, this::finish);
    }

    /** Each choice says whether it is on; a tap turns it the other way and shows the page again. */
    private void chooseLook() {
        BookDialogs.menu(this, look.labels(), () -> toggleLook(0), () -> toggleLook(1), () -> toggleLook(2),
                () -> toggleLook(3));
    }

    private void toggleLook(int index) {
        look = look.toggled(index);
        store.saveMangaLook(look);
        pageView.night(look.night);
        pageView.turnsZoomed(look.keepZoom);
        showMode();
        chooseLook();
    }

    /** From SumiFlow's reading log, as for a book. */
    private void showStats() {
        BookDialogs.stats(this, key);
    }

    /** An EPUB of scans copied as a CBZ into Manga/, in the background; the EPUB stays. */
    private void exportCbz() {
        if (!Shelf.isEpub(series)) {
            toast("Cette série est déjà faite d'images");
            return;
        }
        toast("Export en CBZ…");
        Async.load(() -> CbzExport.report(series), this::toast);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private void switchMode() {
        mode = mode.other();
        store.setMode(key, mode);
        showMode();
    }

    private void chooseChapter() {
        String[] names = new String[chapters.size()];
        for (int i = 0; i < names.length; i++) names[i] = Shelf.displayName(chapters.get(i));
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Chapitres")
                .setSingleChoiceItems(names, at.chapter, (d, which) -> {
                    d.dismiss();
                    openChapter(new MangaPosition(which, 0));
                })
                .show();
    }

    /** Right to left: the left side and a swipe to the right go forward; not while zoomed or scrolling. */
    @Override protected Swipe forwardSwipe() {
        return Swipe.RIGHT;
    }

    /** A book read from left to right turns the other way. */
    @Override protected boolean onSwipe(Swipe swipe) {
        return super.onSwipe(rightToLeft ? swipe : swipe.mirrored());
    }

    @Override protected boolean canTurn() {
        return pageView.turnsPages();
    }

    @Override protected Closeable opened() {
        return source;
    }
}
