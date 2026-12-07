package ch.dumbphone.sumiflow;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.LruCache;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.view.Gravity;
import android.widget.Toast;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.reader.KoreaderSidecar;
import ch.dumbphone.core.reader.MangaPosition;
import ch.dumbphone.core.reader.PdfOutline;
import ch.dumbphone.core.reader.PdfPosition;
import ch.dumbphone.core.reader.ReadingLog;
import ch.dumbphone.core.reader.TableOfContents;
import ch.dumbphone.core.reader.TapZone;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Streams;
import ch.dumbphone.ui.Ui;
import java.io.Closeable;
import java.io.File;
import java.util.List;

/**
 * Reads a PDF page by page, full screen, its white margins left off: tap the sides, swipe or use the volume
 * keys to turn; double tap to zoom (the page is then drawn again, larger, so the text stays sharp). The next
 * page is drawn ahead, as a scanned page can take a second.
 */
public class PdfActivity extends ReaderActivity {
    static final String EXTRA_FILE = "file";

    /** The page shown, the one before and the one drawn ahead. */
    private final LruCache<Integer, Bitmap> drawn = new LruCache<>(3);
    /** How much larger a zoomed page is drawn: enough to be sharp, small enough for the phone's memory. */
    private static final int SHARP = 2;
    private File file;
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
        pageView.setOnZoomIn(this::sharpen);
        holder = new FrameLayout(this);
        holder.addView(Ui.text(this, "Ouverture…", 17, Font.REGULAR, Palette.SECONDARY),
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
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
        holder.removeAllViews();
        holder.addView(pageView, new FrameLayout.LayoutParams(-1, -1));
        indicator = PageBadge.add(this, holder);
        double koreader = KoreaderSidecar.percentFinished(Streams.text(SumiFiles.koreaderSidecar(file)));
        showPage(PdfPosition.startPage(store.position(key), koreader, pages.count));
    }

    /** The time on the last page is logged, the new place saved; the page comes from the cache or is drawn. */
    private void showPage(int index) {
        logReading();
        at = index;
        store.savePosition(key, new MangaPosition(0, at).encode(), (at + 1) / (double) pages.count);
        indicator.setText((at + 1) + " / " + pages.count);
        Bitmap known = drawn.get(at);
        if (known != null) shown(known); else draw(at);
    }

    private void draw(final int index) {
        Async.load(() -> drawAt(index, 1), page -> arrived(index, page));
    }

    private Bitmap drawAt(int index, int times) {
        return pages.draw(index, times * getResources().getDisplayMetrics().widthPixels,
                times * getResources().getDisplayMetrics().heightPixels);
    }

    /** The reader zoomed in: the page is drawn again, larger, and replaces the blurred one if it is still looked at. */
    private void sharpen() {
        final int index = at;
        Async.load(() -> drawAt(index, SHARP), page -> sharpened(index, page));
    }

    private void sharpened(int index, Bitmap page) {
        if (index == at && pageView.isZoomed()) pageView.sharpen(page);
    }

    /** A page drawn after the reader moved on is kept for later. */
    private void arrived(int index, Bitmap page) {
        drawn.put(index, page);
        if (index == at) shown(page);
    }

    private void shown(Bitmap page) {
        pageView.show(page, false);
        if (at + 1 < pages.count && drawn.get(at + 1) == null) draw(at + 1);
    }

    @Override protected void next() {
        if (at + 1 < pages.count) showPage(at + 1);
    }

    @Override protected void previous() {
        if (at > 0) showPage(at - 1);
    }

    @Override protected void menu() {
        BookDialogs.menu(this, new String[] {"Sommaire", "Aller à la page…", "Éclairage", "Fermer le document"},
                this::showContents, this::askPage, this::chooseLight, this::finish);
    }

    private void showContents() {
        final List<PdfOutline.Entry> outline = pages.outline;
        if (outline.isEmpty()) Toast.makeText(this, "Ce PDF n'a pas de sommaire", Toast.LENGTH_SHORT).show();
        else BookDialogs.choose(this, "Sommaire", TableOfContents.lines(outline), PdfOutline.current(outline, at),
                i -> showPage(Math.max(0, Math.min(pages.count - 1, outline.get(i).page))));
    }

    private void askPage() {
        BookDialogs.askPage(this, pages.count, typed -> goToTyped(PdfPosition.typedPage(typed, pages.count)));
    }

    private void goToTyped(int page) {
        if (page >= 0) showPage(page);
    }

    @Override protected Swipe forwardSwipe() {
        return Swipe.LEFT;
    }

    @Override protected boolean canTurn() {
        return pageView.turnsPages();
    }

    @Override protected Closeable opened() {
        return pages;
    }
}
