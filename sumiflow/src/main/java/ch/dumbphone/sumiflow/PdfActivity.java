package ch.dumbphone.sumiflow;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.LruCache;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.reader.KoreaderSidecar;
import ch.dumbphone.core.reader.MangaPosition;
import ch.dumbphone.core.reader.PdfPosition;
import ch.dumbphone.core.reader.ReadingLog;
import ch.dumbphone.core.reader.TapZone;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Streams;
import ch.dumbphone.ui.ThemedActivity;
import java.io.File;

/**
 * Reads a PDF page by page, full screen, its white margins left off: tap the sides, swipe or use the volume
 * keys to turn; double tap to zoom. The next page is drawn ahead, as a scanned page can take a second.
 */
public class PdfActivity extends ThemedActivity {
    static final String EXTRA_FILE = "file";

    private final TurnControls controls = new TurnControls(this::previous, this::next, this::showMenu, Swipe.LEFT,
            () -> this.pageView.turnsPages());
    private final ReadingClock clock = new ReadingClock();
    /** The page shown, the one before and the one drawn ahead. */
    private final LruCache<Integer, Bitmap> drawn = new LruCache<>(3);
    private ReaderStore store;
    private File file;
    private String key;
    private PdfPages pages;
    private int at;
    private FrameLayout holder;
    private MangaPageView pageView;
    private TextView indicator;

    public static void open(Context context, File pdf) {
        context.startActivity(new Intent(context, PdfActivity.class).putExtra(EXTRA_FILE, pdf.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        store = new ReaderStore(this);
        file = new File(getIntent().getStringExtra(EXTRA_FILE));
        key = file.getName();
        pageView = new MangaPageView(this, (x, width) -> controls.tap(TapZone.of(x, width, false)));
        holder = new FrameLayout(this);
        setContentView(holder);
        SumiFiles.append(SumiFiles.log(), ReadingLog.bookLine(key, Shelf.displayName(file), "PDF"));
        final float[] crop = store.crop(file);
        Async.load(() -> PdfPages.open(file, crop), this::opened);
    }

    private void opened(PdfPages opened) {
        if (opened == null || opened.count == 0) {
            Toast.makeText(this, "Ce PDF ne peut pas être ouvert", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        pages = opened;
        store.saveCrop(file, opened.crop);
        holder.addView(pageView, new FrameLayout.LayoutParams(-1, -1));
        indicator = PageBadge.add(this, holder);
        double koreader = KoreaderSidecar.percentFinished(Streams.text(SumiFiles.koreaderSidecar(file)));
        showPage(PdfPosition.startPage(store.position(key), koreader, pages.count));
    }

    /** The time on the last page is logged, the new place saved; the page comes from the cache or is drawn. */
    private void showPage(int index) {
        clock.stop(key, store.progress(key));
        at = index;
        store.savePosition(key, new MangaPosition(0, at).encode(), (at + 1) / (double) pages.count);
        indicator.setText((at + 1) + " / " + pages.count);
        Bitmap known = drawn.get(at);
        if (known != null) shown(known); else draw(at);
    }

    private void draw(final int index) {
        final int width = getResources().getDisplayMetrics().widthPixels;
        final int height = getResources().getDisplayMetrics().heightPixels;
        Async.load(() -> pages.draw(index, width, height), page -> arrived(index, page));
    }

    /** A page drawn after the reader moved on is kept for later. */
    private void arrived(int index, Bitmap page) {
        drawn.put(index, page);
        if (index == at) shown(page);
    }

    private void shown(Bitmap page) {
        pageView.show(page);
        if (at + 1 < pages.count && drawn.get(at + 1) == null) draw(at + 1);
    }

    private void next() {
        if (at + 1 < pages.count) showPage(at + 1);
    }

    private void previous() {
        if (at > 0) showPage(at - 1);
    }

    private void showMenu() {
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setItems(new String[] {"Aller à la page…", "Fermer le document"}, (d, which) -> menuChoice(which))
                .show();
    }

    private void menuChoice(int which) {
        Runnable[] actions = {this::askPage, this::finish};
        actions[which].run();
    }

    private void askPage() {
        BookDialogs.askPage(this, pages.count, typed -> goToTyped(PdfPosition.typedPage(typed, pages.count)));
    }

    private void goToTyped(int page) {
        if (page >= 0) showPage(page);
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
        SumiFiles.close(pages);
        super.onDestroy();
    }
}
