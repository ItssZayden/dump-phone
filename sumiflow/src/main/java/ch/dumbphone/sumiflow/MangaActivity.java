package ch.dumbphone.sumiflow;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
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
import ch.dumbphone.core.reader.MangaMode;
import ch.dumbphone.core.reader.MangaPosition;
import ch.dumbphone.core.reader.ReadingLog;
import ch.dumbphone.core.reader.TapZone;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Reads a manga series, full screen: page by page from right to left (tap or swipe; double tap to zoom),
 * or as one long vertical strip. The mode is kept per series; the menu opens with a tap in the middle.
 */
public class MangaActivity extends ThemedActivity {
    static final String EXTRA_SERIES = "series";

    /** Right to left: the left side and a swipe to the right go forward; not while zoomed or scrolling. */
    private final TurnControls controls = new TurnControls(this::previous, this::next, this::showMenu, Swipe.RIGHT,
            () -> this.pageView.turnsPages());
    private final ReadingClock clock = new ReadingClock();
    private ReaderStore store;
    private String key;
    private List<File> chapters;
    private MangaMode mode;
    private PageSource source;
    private MangaPosition at = new MangaPosition(0, 0);
    private int count;
    private FrameLayout holder;
    /** Kept while scrolling, off screen. */
    private MangaPageView pageView;
    private TextView indicator;

    public static void open(Context context, File series) {
        context.startActivity(new Intent(context, MangaActivity.class).putExtra(EXTRA_SERIES, series.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        store = new ReaderStore(this);
        File series = new File(getIntent().getStringExtra(EXTRA_SERIES));
        key = "manga:" + series.getName();
        chapters = Shelf.chapters(series);
        mode = store.mode(key);
        pageView = new MangaPageView(this, (x, width) -> controls.tap(TapZone.of(x, width, true)));
        holder = new FrameLayout(this);
        setContentView(holder);
        SumiFiles.append(SumiFiles.log(), ReadingLog.bookLine(key, Shelf.displayName(series), "Manga"));
        openChapter(MangaPosition.decode(store.position(key)));
    }

    private void openChapter(final MangaPosition target) {
        SumiFiles.close(source);
        source = null;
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
            Toast.makeText(this, "Ce chapitre ne peut pas être ouvert", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        source = opened;
        count = opened.pages.size();
        at = new MangaPosition(Math.min(target.chapter, chapters.size() - 1), target.pageIn(count));
        showMode();
    }

    private static boolean isEmpty(PageSource opened) {
        return opened == null || opened.pages.isEmpty();
    }

    private void showMode() {
        holder.removeAllViews();
        if (mode == MangaMode.PAGES) showPages(); else showStrip();
    }

    private void showPages() {
        holder.addView(pageView, new FrameLayout.LayoutParams(-1, -1));
        indicator = Ui.text(this, "", 12, Font.MEDIUM, Palette.SECONDARY);
        indicator.setBackground(Ui.rounded(Palette.CARD, Ui.dp(this, 10)));
        int pad = Ui.dp(this, 6);
        indicator.setPadding(2 * pad, pad, 2 * pad, pad);
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        place.bottomMargin = pad;
        holder.addView(indicator, place);
        showPage(at.page);
    }

    private void showPage(int index) {
        moveTo(index);
        indicator.setText((index + 1) + " / " + count + "  ·  chapitre " + (at.chapter + 1) + " sur " + chapters.size());
        final MangaPosition wanted = at;
        Async.load(() -> PageDecoder.decode(source, wanted.page, 2 * screenWidth()), page -> decoded(wanted, page));
    }

    /** A page that arrives after the reader moved on is dropped. */
    private void decoded(MangaPosition wanted, Bitmap page) {
        if (wanted == at) pageView.show(page);
    }

    /** The page shown changes: the time on the last one is logged, the new place is saved. */
    private void moveTo(int index) {
        clock.stop(key, store.progress(key));
        at = new MangaPosition(at.chapter, index);
        store.savePosition(key, at.encode(), at.progress(count, chapters.size()));
    }

    private void showStrip() {
        final PageSource strip = source;
        final int width = screenWidth();
        Async.load(() -> heights(strip, width), heights -> stripMeasured(strip, width, heights));
    }

    private static int[] heights(PageSource strip, int width) {
        int[] heights = new int[strip.pages.size()];
        for (int i = 0; i < heights.length; i++) heights[i] = PageDecoder.heightAt(strip, i, width);
        return heights;
    }

    private void stripMeasured(PageSource strip, int width, int[] heights) {
        if (strip != source) return;
        ListView list = new ListView(this);
        list.setDivider(null);
        list.addFooterView(stripEnd(), null, false);
        list.setAdapter(new ScrollPages(this, strip, width, heights));
        list.setSelection(at.page);
        list.setOnItemClickListener((parent, view, position, id) -> showMenu());
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView view, int state) {
                // only the first page in view matters
            }

            @Override public void onScroll(AbsListView view, int first, int visible, int total) {
                scrolledTo(Math.min(first, count - 1));
            }
        });
        holder.addView(list, new FrameLayout.LayoutParams(-1, -1));
    }

    private void scrolledTo(int first) {
        if (first != at.page) moveTo(first);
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

    private void next() {
        go(at.next(count, chapters.size()));
    }

    private void previous() {
        go(at.previous());
    }

    private void go(MangaPosition target) {
        if (target != null) goTo(target);
    }

    private void goTo(MangaPosition target) {
        if (target.chapter == at.chapter) showPage(target.page); else openChapter(target);
    }

    private void showMenu() {
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setItems(new String[] {"Lire en : " + mode.other().label, "Chapitres", "Fermer la série"},
                        (d, which) -> menuChoice(which))
                .show();
    }

    private void menuChoice(int which) {
        Runnable[] actions = {this::switchMode, this::chooseChapter, this::finish};
        actions[which].run();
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

    @Override protected boolean onSwipe(Swipe swipe) {
        return controls.swipe(swipe);
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        return controls.key(code) || super.onKeyDown(code, event);
    }

    @Override protected void onShow() {
        clock.restart();
    }

    @Override protected void onPause() {
        clock.stop(key, store.progress(key));
        super.onPause();
    }

    @Override protected void onDestroy() {
        SumiFiles.close(source);
        super.onDestroy();
    }
}
