package ch.dumbphone.sumiflow;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.dict.Dictionaries;
import ch.dumbphone.core.dict.DictionaryPage;
import ch.dumbphone.core.Durations;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.menu.MenuActivation;
import ch.dumbphone.core.menu.ConfigMenu;
import ch.dumbphone.core.menu.MenuZone;
import ch.dumbphone.core.menu.TouchMenu;
import ch.dumbphone.core.reader.BookLink;
import ch.dumbphone.core.reader.BookPages;
import ch.dumbphone.core.reader.BookPosition;
import ch.dumbphone.core.reader.BookStats;
import ch.dumbphone.core.reader.BookSearch;
import ch.dumbphone.core.reader.Comfort;
import ch.dumbphone.core.reader.Bookmark;
import ch.dumbphone.core.reader.Bookmarks;
import ch.dumbphone.core.reader.Footnote;
import ch.dumbphone.core.reader.GoTo;
import ch.dumbphone.core.reader.Highlight;
import ch.dumbphone.core.reader.Highlights;
import ch.dumbphone.core.reader.HighlightsExport;
import ch.dumbphone.core.reader.KoreaderSidecar;
import ch.dumbphone.core.reader.LayoutAnchor;
import ch.dumbphone.core.reader.Pages;
import ch.dumbphone.core.reader.ReaderCss;
import ch.dumbphone.core.reader.ReaderSettings;
import ch.dumbphone.core.reader.ReadingLog;
import ch.dumbphone.core.reader.Resume;
import ch.dumbphone.core.reader.TableOfContents;
import ch.dumbphone.core.reader.TapZone;
import ch.dumbphone.core.reader.ReadingSpeed;
import ch.dumbphone.core.reader.StatusBar;
import ch.dumbphone.core.reader.Trail;
import ch.dumbphone.core.reader.TocEntry;
import ch.dumbphone.ui.Streams;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Reads one EPUB, full screen, page by page. The browser engine lays each chapter out in screen-wide
 * columns; taps on the sides, swipes and the volume keys turn the pages; a tap in the middle opens the menu.
 */
public class BookActivity extends ReaderActivity implements ReaderMenu.Listener, BookMenu.Reader {
    static final String EXTRA_FILE = "file";
    private static final int MAX_FOUND = 100;

    private final LayoutAnchor kept = new LayoutAnchor();

    private ReaderSettings settings;
    /** Continuous mode: the chapter is one long column the finger moves freely. */
    private boolean scrolling;
    private FreeScroll freeScroll;
    private File file;
    private EpubBook book;
    private WebView web;
    private TextView done;
    private TextView left;
    /** The time and the battery, in the middle of the bar. */
    private TextView clock;
    /** What the bar under the page shows: see {@link StatusBar}. */
    private int status;
    /** How long a page of this book takes, for the time left. */
    private ReadingSpeed speed = ReadingSpeed.of("", "");
    /** How much text each chapter holds, to guess the pages of the book; the file sizes until it is known. */
    private long[] weights = new long[0];
    /** The pages of each chapter laid out with the present settings; 0 for the others. */
    private int[] known = new int[0];
    /** Share of the book read, as last shown. */
    private double overall;
    private ProgressLine line;
    private ReaderMenu menu;
    /** The whole screen, to lay KOReader's top menu over the page. */
    private FrameLayout root;
    /** KOReader's top menu while it is open, else null. */
    private MenuLayer layer;
    private TopMenu topMenu;
    private BottomMenu bottomMenu;
    /** KOReader's folded corner, shown on a page with a bookmark. */
    private KoIcons.IconView dogEar;
    /** When the timer rings, in the clock of {@link System#currentTimeMillis()}; 0 when it is off. */
    private long timerEnd;
    /** The last search and what it found, for « Derniers résultats de recherche en texte intégral ». */
    private String lastWords;
    private List<Found> lastFound;
    private int chapter;
    private int page;
    private int pages = 1;
    /** Where to land once the chapter being loaded has been laid out. */
    private double landing;
    /** Words to highlight once the chapter being loaded has been laid out, without accents; or null. */
    private String seeking;
    /** Which of the chapter's matches was chosen, counting from 0. */
    private int seekingNth;
    /** Which of the chapter's highlights to land on once it has been laid out, counting from 0; or -1. */
    private int focus = -1;
    /** The places a jump left, for « Retour ». */
    private final Trail trail = new Trail();
    /** Night, light, pages turned by themselves, the screen sideways. */
    private Comfort comfort;
    /** Night as the page shows it now: with automatic night, it depends on the hour. */
    private boolean nightShown;
    private final Handler handler = new Handler();
    private final Runnable autoTurn = this::turnByItself;
    private final Runnable ring = this::timerRang;
    /** The page and the bar under it, painted for the night or the day. */
    private LinearLayout column;
    /**
     * Counts the loads: each address differs from the last, else a new #anchor alone would only move inside the
     * page shown, without a new layout in the new style. The book's server leaves "?v=" out.
     */
    private int loads;

    public static void open(Context context, File epub) {
        context.startActivity(new Intent(context, BookActivity.class).putExtra(EXTRA_FILE, epub.getPath()));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        store = new ReaderStore(this);
        settings = store.settings();
        scrolling = store.scrolling();
        status = store.status();
        comfort = store.comfort();
        useWindow();
        file = new File(getIntent().getStringExtra(EXTRA_FILE));
        key = file.getName();
        setContentView(screen());
        paint();
        Async.load(() -> openOrNull(file), this::opened);
    }

    private View screen() {
        root = new FrameLayout(this);
        column = Ui.column(this);
        web = new WebView(this);
        column.addView(web, new LinearLayout.LayoutParams(-1, 0, 1f));
        column.addView(footer(), Ui.matchWidth());
        root.addView(column, new FrameLayout.LayoutParams(-1, -1));
        menu = new ReaderMenu(this, settings, comfort, this);
        menu.setVisibility(View.GONE);
        FrameLayout.LayoutParams bottom = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        int gap = Ui.dp(this, 12);
        bottom.setMargins(gap, gap, gap, gap);
        root.addView(menu, bottom);
        dogEar = new KoIcons.IconView(this, "dogear", Palette.LABEL);
        dogEar.setVisibility(View.GONE);
        int ear = Ui.dp(this, 22);
        root.addView(dogEar, new FrameLayout.LayoutParams(ear, ear, Gravity.TOP | Gravity.END));
        return root;
    }

    private View footer() {
        LinearLayout footer = Ui.column(this);
        int side = Ui.dp(this, 16);
        footer.setPadding(side, Ui.dp(this, 4), side, Ui.dp(this, 6));
        line = new ProgressLine(this);
        footer.addView(line, Ui.matchWidth());
        LinearLayout texts = new LinearLayout(this);
        done = Ui.text(this, "", 12, Font.MEDIUM, Palette.SECONDARY);
        clock = Ui.text(this, "", 12, Font.MEDIUM, Palette.SECONDARY);
        left = Ui.text(this, "", 12, Font.MEDIUM, Palette.SECONDARY);
        left.setGravity(Gravity.END);
        texts.addView(done, new LinearLayout.LayoutParams(0, -2, 1f));
        texts.addView(clock, new LinearLayout.LayoutParams(-2, -2));
        texts.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        footer.addView(texts, Ui.matchWidth());
        footer.setOnClickListener(v -> nextStatus());
        return footer;
    }

    private static EpubBook openOrNull(File file) {
        try {
            return EpubBook.open(file);
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
    }

    private void opened(EpubBook opened) {
        if (opened == null) {
            Toast.makeText(this, "Ce livre ne peut pas être ouvert", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        book = opened;
        speed = ReadingSpeed.of(Streams.text(SumiFiles.log()), key);
        SumiFiles.append(SumiFiles.log(), ReadingLog.bookLine(key, book.pack.title, book.pack.author));
        line.setMarks(BookPosition.marks(book.sizes));
        weights = book.sizes;
        known = new int[book.sizes.length];
        Async.load(book::letters, this::weighed);
        takeKoreaderHighlights();
        exportHighlights();
        Lexicon.prepare(this);
        prepareWeb();
        Resume start = startPosition();
        load(start.chapter, start.fraction, start.anchor);
    }

    /** SumiFlow's own place or KOReader's, the newest; else the start. */
    private Resume startPosition() {
        File sidecar = SumiFiles.koreaderSidecar(file);
        return Resume.choose(store.position(key), store.positionTime(key), Streams.text(sidecar), sidecar.lastModified(),
                book.sizes);
    }

    /** Once per book: KOReader's highlights join SumiFlow's. */
    private void takeKoreaderHighlights() {
        if (store.koreaderTaken(key)) return;
        List<Highlight> theirs = KoreaderSidecar.highlights(Streams.text(SumiFiles.koreaderSidecar(file)));
        store.saveHighlights(key, Highlights.addAll(store.highlights(key), theirs));
        store.markKoreaderTaken(key);
    }

    /** The highlights are kept, and copied as a Markdown file that can be read outside the reader. */
    private void keepHighlights(List<Highlight> list) {
        store.saveHighlights(key, list);
        exportHighlights();
    }

    /** A book without highlights has no copy: an old one is removed. */
    private void exportHighlights() {
        List<Highlight> list = store.highlights(key);
        File copy = SumiFiles.notesExport(file);
        if (list.isEmpty()) copy.delete();
        else SumiFiles.replace(copy, HighlightsExport.markdown(book.pack.title, book.pack.author, list,
                chapter -> TableOfContents.titleOf(book.toc, book.pack.spine, chapter)));
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void prepareWeb() {
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setCacheMode(WebSettings.LOAD_NO_CACHE);
        ws.setSupportZoom(false);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setWebViewClient(new BookServer(book, getAssets(),
                () -> ReaderCss.of(settings, shown().background(Palette.BACKGROUND), shown().text(Palette.LABEL),
                        Palette.ACCENT)));
        web.addJavascriptInterface(new Pager(), "Sumi");
        GestureDetector detector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapUp(MotionEvent e) {
                float x = e.getX();
                float y = e.getY();
                web.evaluateJavascript("sumiLinkAt(" + x + "," + y + "," + web.getWidth() + ")",
                        found -> tapped(found, x, y));
                return true;
            }

            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (a == null) return false;
                Swipe swipe = Swipe.of(b.getX() - a.getX(), b.getY() - a.getY(), vx, vy);
                return flung(a.getX(), a.getY(), swipe) || flungDown(swipe, vy);
            }

            @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                if (scrolling) freeScroll.drag(dy);
                return scrolling;
            }

            @Override public void onLongPress(MotionEvent e) {
                web.evaluateJavascript("sumiPick(" + e.getX() + "," + e.getY() + "," + web.getWidth() + ")", null);
            }
        });
        freeScroll = new FreeScroll(web, () -> web.evaluateJavascript("sumiShown()", this::scrolledTo));
        web.setOnTouchListener((v, e) -> touched(detector, e));
    }

    /** Every touch is the reader's; in continuous mode, the chapter may go on moving after the finger is lifted. */
    private boolean touched(GestureDetector detector, MotionEvent e) {
        detector.onTouchEvent(e);
        if (scrolling && e.getActionMasked() == MotionEvent.ACTION_UP) freeScroll.watch();
        return true;
    }

    /** In continuous mode, a fling up or down throws the chapter; at its end, it turns to the next or previous. */
    private boolean flungDown(Swipe swipe, float vy) {
        boolean throwing = scrolling && isVertical(swipe);
        if (throwing) throwOrTurn(swipe, vy);
        return throwing;
    }

    private void throwOrTurn(Swipe swipe, float vy) {
        if (!freeScroll.fling(vy)) turnPast(swipe);
    }

    private static boolean isVertical(Swipe swipe) {
        return swipe == Swipe.UP || swipe == Swipe.DOWN;
    }

    private void turnPast(Swipe swipe) {
        if (swipe == Swipe.UP) next(); else previous();
    }

    /** The chapter stopped moving: the page on screen is the place reached, without moving it again. */
    private void scrolledTo(String shown) {
        int at = pageOrNone(shown);
        if (isOtherPage(at)) landOn(at);
    }

    private static int pageOrNone(String shown) {
        try {
            return Integer.parseInt(shown.trim());
        } catch (NumberFormatException changing) {
            return -1;
        }
    }

    private boolean isOtherPage(int at) {
        return at != page && at >= 0 && at < pages;
    }

    /**
     * A tap on a link follows it, as in KOReader where links come first; at the top of the page it opens KOReader's
     * top menu with the bottom one, at the bottom the bottom menu, in the top right corner it marks the page;
     * elsewhere it turns the page or opens the panel.
     */
    private void tapped(String found, float x, float y) {
        JSONObject link = linkOrNull(found);
        if (link != null) follow(link);
        else if (book != null) tappedPage(x, y);
    }

    private void tappedPage(float x, float y) {
        MenuZone zone = MenuZone.of(x, y, web.getWidth(), web.getHeight(), store.menuActivation().tap);
        if (zone == MenuZone.NONE) controls.tap(TapZone.of(x, web.getWidth(), false)); else tappedZone(zone, x);
    }

    private void tappedZone(MenuZone zone, float x) {
        if (zone == MenuZone.BOOKMARK) toggleBookmark(); else showMenus(x, zone == MenuZone.MENU);
    }

    /** As in KOReader, a swipe down from the top opens the menus, a swipe up from the bottom the bottom menu. */
    private boolean flung(float x, float y, Swipe swipe) {
        MenuZone zone = MenuZone.ofSwipe(y, web.getHeight(), swipe, store.menuActivation().swipe);
        if (zone != MenuZone.NONE) showMenus(x, zone == MenuZone.MENU);
        return zone != MenuZone.NONE;
    }

    private static JSONObject linkOrNull(String json) {
        try {
            return new JSONObject(json);
        } catch (JSONException none) {
            return null;
        }
    }

    private void follow(JSONObject link) {
        BookLink to = BookLink.of(book.pack.spine, chapter, link.optString("href"));
        if (to == null) toast("Ce lien mène hors du livre"); else followIn(to, link);
    }

    /** A note call opens the note over the page, like KOReader; any other link leaves the page. */
    private void followIn(BookLink to, JSONObject link) {
        String note = Footnote.popup(link.optString("label"), link.optString("type"), link.optString("note"));
        if (note.isEmpty()) jump(to); else BookDialogs.note(this, note, () -> jump(to));
    }

    private void jump(BookLink to) {
        jump(to.chapter, to.anchor);
    }

    private void jump(int target, String anchor) {
        leaveHere();
        load(target, 0, anchor);
    }

    /** Before a jump: the page left is kept for « Retour ». */
    private void leaveHere() {
        if (trail.isEmpty()) toast("La touche Retour ramène ici");
        trail.leave(here());
    }

    private void leaveFor(BookPosition at) {
        leaveHere();
        load(at.chapter, at.fraction);
    }

    /** False when no jump is left to undo. */
    private boolean goBack() {
        BookPosition at = trail.back(here());
        if (at != null) load(at.chapter, at.fraction);
        return at != null;
    }

    /** Called by the page script from the browser's own thread. */
    private final class Pager {
        /** Read by the page script on its own thread: the field may be changing on the main one. */
        @JavascriptInterface public boolean scrolling() {
            return scrolling;
        }

        @JavascriptInterface public void laidOut(final int count, final int anchorPage) {
            runOnUiThread(() -> laidOutAs(count, anchorPage));
        }

        @JavascriptInterface public void found(final int page) {
            runOnUiThread(() -> show(page));
        }

        @JavascriptInterface public void wordPressed(final String word) {
            runOnUiThread(() -> lookUp(word));
        }

        @JavascriptInterface public void picked(final String words, final int nth, final double fraction) {
            runOnUiThread(() -> chosen(new Highlight(chapter, fraction, words, nth, "")));
        }
    }

    /** The highlights are painted first; landing on one of them waits for the page script's answer. */
    private void laidOutAs(int count, int anchorPage) {
        pages = count;
        known[chapter] = count;
        paintHighlights();
        if (focus < 0) arrive(anchorPage);
        focus = -1;
    }

    private void arrive(int anchorPage) {
        if (seeking != null) seek(); else show(startPage(anchorPage));
    }

    private void paintHighlights() {
        String list = Highlights.forPage(Highlights.inChapter(store.highlights(key), chapter));
        web.evaluateJavascript("sumiHighlights(" + list + "," + focus + "," + Pages.of(landing, pages) + ")", null);
    }

    /** The page of the #anchor asked for, else the share of the chapter to land on. */
    private int startPage(int anchorPage) {
        return anchorPage >= 0 ? anchorPage : Pages.of(landing, pages);
    }

    /** Highlights the words searched for; the page script then says on which page the first one is. */
    private void seek() {
        String words = seeking;
        seeking = null;
        web.evaluateJavascript("sumiMark(" + JSONObject.quote(words) + "," + Pages.of(landing, pages) + "," + seekingNth + ")",
                null);
    }

    private void load(int index, double fraction) {
        load(index, fraction, "");
    }

    private void load(int index, double fraction, String anchor) {
        chapter = index;
        landing = fraction;
        web.clearCache(false);
        String hash = anchor.isEmpty() ? "" : "#" + Uri.encode(anchor);
        web.loadUrl(BookServer.HOST + Uri.encode(book.pack.spine.get(index), "/") + "?v=" + (++loads) + hash);
    }

    private BookPosition here() {
        return new BookPosition(chapter, Pages.fraction(page, pages));
    }

    private void show(int index) {
        landOn(index);
        web.evaluateJavascript("sumiGo(" + index + ")", null);
    }

    /** The page {@code index} is the reader's place: kept, logged, and told in the bar under it. */
    private void landOn(int index) {
        speed = speed.read(logReading());
        page = index;
        kept.laidOut(index);
        BookPosition at = here();
        overall = BookPosition.overall(book.sizes, at);
        store.savePosition(key, at.encode(), overall);
        line.setProgress(overall);
        showStatus();
        planTurn();
        dogEar.setVisibility(bookmarkHere() >= 0 ? View.VISIBLE : View.GONE);
        if (shown().night != nightShown) recolour();
    }

    /** The comfort as shown at this hour: automatic night is night from 21 h to 7 h. */
    private Comfort shown() {
        return comfort.at(Calendar.getInstance().get(Calendar.HOUR_OF_DAY));
    }

    /** Night came or went: the page and its chapter take the new colours. */
    private void recolour() {
        paint();
        redrawMenus();
        relayout();
    }

    /** The bar under the page: where the reader is, the time and the battery, what is left. */
    private void showStatus() {
        StatusBar.Figures figures = new StatusBar.Figures(overall, pagesNow(), chapter, page, speed.secondsPerPage());
        done.setText(StatusBar.left(status, figures));
        left.setText(StatusBar.right(status, figures));
        Calendar now = Calendar.getInstance();
        clock.setText(StatusBar.clock(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), battery()));
    }

    private BookPages pagesNow() {
        return BookPages.of(weights, known);
    }

    /** The text of each chapter is counted: the pages of the book are guessed from it from now on. */
    private void weighed(long[] letters) {
        weights = letters;
        showStatus();
    }

    /** The battery's charge, in percent; the last known charge, as Android keeps it, needs no permission. */
    private int battery() {
        Intent state = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return state == null ? 0 : state.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100
                / Math.max(1, state.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
    }

    /** A tap on the bar shows other figures, and the bar keeps them for the next books. */
    private void nextStatus() {
        status = StatusBar.next(status);
        store.saveStatus(status);
        if (book != null) showStatus();
    }

    @Override public void askPlace() {
        menu.setVisibility(View.GONE);
        BookDialogs.place(this, overall, pagesNow().total(), this::placeName,
                (typed, slid) -> goToPlace(GoTo.where(typed, slid, book.sizes, pagesNow())));
    }

    /** "42 %  ·  Chapter's title". */
    private String placeName(double fraction) {
        int at = BookPosition.locate(book.sizes, fraction).chapter;
        return Math.round(fraction * 100) + " %  \u00b7  " + TableOfContents.titleOf(book.toc, book.pack.spine, at);
    }

    private void goToPlace(BookPosition place) {
        if (place == null) toast("Tapez un numéro de page ou un pourcentage");
        else leaveFor(place);
    }

    @Override protected void next() {
        if (page + 1 < pages) show(page + 1); else nextChapter();
    }

    private void nextChapter() {
        if (chapter + 1 < book.pack.spine.size()) load(chapter + 1, 0);
    }

    @Override protected void previous() {
        if (page > 0) show(page - 1); else previousChapter();
    }

    private void previousChapter() {
        if (chapter > 0) load(chapter - 1, 1.0);
    }

    @Override protected void menu() {
        toggleMenu();
    }

    @Override protected Swipe forwardSwipe() {
        return Swipe.LEFT;
    }

    /** Not while KOReader's menus are open: their own swipes turn their pages. */
    @Override protected boolean canTurn() {
        return book != null && layer == null;
    }

    private void toggleMenu() {
        menu.showBack(!trail.isEmpty());
        menu.setVisibility(menu.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    }

    /**
     * New settings: the chapter is laid out again and opens at the first character that was on the page, so
     * the reader stays at the same words (the share of the chapter is only a fallback: pictures and titles
     * do not grow with the text). Changes made in a row, without turning a page, keep that same character.
     */
    @Override public void apply(ReaderSettings chosen) {
        settings = chosen;
        store.save(chosen);
        menu.sync(settings, comfort);
        redrawMenus();
        relayout();
    }

    /** A change made from a menu, or in a box opened from it, shows at once in both menus, still open. */
    private void redrawMenus() {
        if (topMenu != null) topMenu.render();
        if (bottomMenu != null) bottomMenu.render();
    }

    private void relayout() {
        known = new int[known.length];
        String again = kept.reusable(chapter, page);
        if (again != null) reopenAt(again);
        else web.evaluateJavascript("sumiFirstChar()", first -> reopenAt(Pages.charAnchor(first)));
    }

    private void reopenAt(String anchor) {
        kept.opening(chapter, anchor);
        load(chapter, Pages.fraction(page, pages), anchor);
    }

    /** Night lays the chapter out again in its colours; held sideways, the screen is made again. */
    @Override public void comfort(Comfort chosen) {
        comfort = chosen;
        boolean recolour = shown().night != nightShown;
        store.saveComfort(chosen);
        menu.sync(settings, comfort);
        redrawMenus();
        useWindow();
        paint();
        planTurn();
        if (recolour) relayout();
    }

    private void useWindow() {
        setRequestedOrientation(comfort.landscape ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        WindowManager.LayoutParams window = getWindow().getAttributes();
        window.screenBrightness = comfort.brightness();
        getWindow().setAttributes(window);
    }

    private void paint() {
        Comfort now = shown();
        nightShown = now.night;
        int background = now.background(Palette.BACKGROUND);
        int grey = now.secondary(Palette.SECONDARY);
        column.setBackgroundColor(background);
        web.setBackgroundColor(background);
        line.setCut(background);
        dogEar.setColor(now.text(Palette.LABEL));
        done.setTextColor(grey);
        clock.setTextColor(grey);
        left.setTextColor(grey);
    }

    /** The next page in a while, when pages turn by themselves; each turn, by hand or not, starts the wait again. */
    private void planTurn() {
        handler.removeCallbacks(autoTurn);
        if (comfort.turnMillis() > 0) handler.postDelayed(autoTurn, comfort.turnMillis());
    }

    /** Not behind a dialog nor with the screen off: the wait starts again when the screen is back. */
    private void turnByItself() {
        if (hasWindowFocus()) next();
    }

    @Override public void timer(int minutes) {
        handler.removeCallbacks(ring);
        timerEnd = minutes > 0 ? System.currentTimeMillis() + minutes * 60_000L : 0;
        menu.timerSet(minutes);
        redrawMenus();
        if (minutes > 0) handler.postDelayed(ring, minutes * 60_000L);
    }

    /** Time is up: the pages stop turning by themselves until the next turn by hand. */
    private void timerRang() {
        timerEnd = 0;
        handler.removeCallbacks(autoTurn);
        menu.timerDone();
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Minuteur")
                .setMessage("Le temps de lecture est fini.")
                .setPositiveButton("OK", null)
                .show();
    }

    @Override protected void onShow() {
        super.onShow();
        if (book == null) return;
        planTurn();
        if (shown().night != nightShown) recolour();
    }

    @Override public void back() {
        menu.setVisibility(View.GONE);
        goBack();
    }

    @Override public void close() {
        finish();
    }

    @Override public void showContents() {
        menu.setVisibility(View.GONE);
        if (book.toc.isEmpty()) toast("Ce livre n'a pas de sommaire");
        else BookDialogs.choose(this, "Sommaire", TableOfContents.lines(book.toc),
                TableOfContents.current(book.toc, book.pack.spine, chapter), i -> goTo(book.toc.get(i)));
    }

    private void goTo(TocEntry entry) {
        int target = TableOfContents.chapterOf(entry, book.pack.spine);
        if (target >= 0) jump(target, entry.anchor);
    }

    /** As KOReader's « Signets », the bookmarks then the highlights and notes, in one list. */
    @Override public void showBookmarks() {
        menu.setVisibility(View.GONE);
        List<Bookmark> marks = store.bookmarks(key);
        List<Highlight> notes = store.highlights(key);
        String[] lines = highlightLines(notes);
        String[] items = new String[1 + marks.size() + lines.length];
        items[0] = "+  Marquer cette page";
        for (int i = 0; i < marks.size(); i++) items[i + 1] = marks.get(i).label;
        System.arraycopy(lines, 0, items, 1 + marks.size(), lines.length);
        BookDialogs.choose(this, "Signets", items, -1, i -> bookmarkChosen(marks, notes, i));
    }

    private void bookmarkChosen(List<Bookmark> marks, List<Highlight> notes, int item) {
        if (item == 0) addBookmark(); else openAnnotation(marks, notes, item - 1);
    }

    private void openAnnotation(List<Bookmark> marks, List<Highlight> notes, int index) {
        if (index < marks.size()) openBookmark(marks, index); else openHighlight(notes, index - marks.size());
    }

    /** The bookmark at the start of the page shown, or -1. */
    private int bookmarkHere() {
        return Bookmarks.indexAt(store.bookmarks(key), here());
    }

    /** KOReader's tap in the top right corner: the page gets a bookmark, or loses it. */
    private void toggleBookmark() {
        int at = bookmarkHere();
        if (at < 0) addBookmark();
        else store.saveBookmarks(key, Bookmarks.remove(store.bookmarks(key), at));
        dogEar.setVisibility(at < 0 ? View.VISIBLE : View.GONE);
    }

    private void openBookmark(List<Bookmark> marks, int index) {
        Bookmark mark = marks.get(index);
        BookDialogs.bookmark(this, mark.label, () -> leaveFor(mark.at),
                () -> store.saveBookmarks(key, Bookmarks.remove(marks, index)));
    }

    /** Named after the chapter and how far into the book it is. */
    private void addBookmark() {
        String label = TableOfContents.titleOf(book.toc, book.pack.spine, chapter) + "  ·  " + Math.round(overall * 100) + " %";
        store.saveBookmarks(key, Bookmarks.add(store.bookmarks(key), new Bookmark(here(), label)));
        dogEar.setVisibility(View.VISIBLE);
    }

    /**
     * A long press shows the word's definitions; the word stays marked in case a highlight starts there. « Plus… »
     * keeps it in a deck of Apprendre, or shows its Wikipédia page.
     */
    private void lookUp(String word) {
        Async.load(() -> Dictionaries.lookup(Lexicon.all(this), word),
                found -> BookDialogs.definition(this, word, DictionaryPage.html(found, Lexicon.all(this).size()),
                        () -> toast("Appui long sur le dernier mot"),
                        () -> web.evaluateJavascript("sumiCancelPick()", null),
                        () -> WordActions.offer(this, word, found)));
    }

    /** Words chosen by two long presses: highlighted as they are, or with a note. */
    private void chosen(Highlight words) {
        BookDialogs.chosenWords(this, words.text, () -> saveHighlight(words), () -> askNote(words));
    }

    private void askNote(Highlight h) {
        BookDialogs.askNote(this, h.note, note -> saveHighlight(h.withNote(note)));
    }

    private void saveHighlight(Highlight h) {
        keepHighlights(Highlights.add(store.highlights(key), h));
        paintHighlights();
    }

    @Override public void showHighlights() {
        menu.setVisibility(View.GONE);
        List<Highlight> list = store.highlights(key);
        if (list.isEmpty()) toast("Pas encore de notes : appui long sur le premier mot, puis sur le dernier");
        else BookDialogs.choose(this, "Notes", highlightLines(list), -1, i -> openHighlight(list, i));
    }

    private String[] highlightLines(List<Highlight> list) {
        String[] lines = new String[list.size()];
        for (int i = 0; i < lines.length; i++) lines[i] = highlightLine(list.get(i));
        return lines;
    }

    /** Chapter, words, and the note when there is one. */
    private String highlightLine(Highlight h) {
        String words = TableOfContents.titleOf(book.toc, book.pack.spine, h.chapter) + "\n« " + h.text + " »";
        return h.note.isEmpty() ? words : words + "\n" + h.note;
    }

    private void openHighlight(List<Highlight> list, int index) {
        Highlight h = list.get(index);
        BookDialogs.highlight(this, "« " + h.text + " »", () -> goToHighlight(list, index), () -> askNote(h),
                () -> deleteHighlight(list, index));
    }

    private void goToHighlight(List<Highlight> list, int index) {
        focus = Highlights.rankInChapter(list, index);
        leaveHere();
        load(list.get(index).chapter, list.get(index).fraction);
    }

    private void deleteHighlight(List<Highlight> list, int index) {
        keepHighlights(Highlights.remove(list, index));
        paintHighlights();
    }

    @Override public void search() {
        menu.setVisibility(View.GONE);
        BookDialogs.askWords(this, this::searchFor);
    }

    private void searchFor(String words) {
        if (words.isEmpty()) return;
        toast("Recherche…");
        Async.load(() -> findAll(words), found -> showFound(words, found));
    }

    /** One place a search found: its chapter, which match it is there, roughly how far in, and the text around it. */
    private static final class Found {
        final int chapter;
        final int nth;
        final double fraction;
        final String snippet;

        Found(int chapter, int nth, double fraction, String snippet) {
            this.chapter = chapter;
            this.nth = nth;
            this.fraction = fraction;
            this.snippet = snippet;
        }
    }

    /** Every chapter, in order, up to a hundred places. */
    private List<Found> findAll(String words) {
        List<Found> found = new ArrayList<>();
        for (int i = 0; i < book.pack.spine.size() && found.size() < MAX_FOUND; i++) addFound(found, i, words);
        return found;
    }

    private void addFound(List<Found> found, int chapterIndex, String words) {
        String plain = BookSearch.plainText(textOf(chapterIndex));
        List<BookSearch.Hit> hits = BookSearch.find(plain, words, MAX_FOUND - found.size());
        for (int n = 0; n < hits.size(); n++) {
            found.add(new Found(chapterIndex, n, hits.get(n).offset / (double) plain.length(), hits.get(n).snippet));
        }
    }

    private String textOf(int chapterIndex) {
        try {
            return book.text(book.pack.spine.get(chapterIndex));
        } catch (IOException unreadable) {
            return "";
        }
    }

    private void showFound(String words, List<Found> found) {
        lastWords = words;
        lastFound = found;
        if (found.isEmpty()) toast("Rien trouvé pour « " + words + " »");
        else BookDialogs.choose(this, results(found.size()), lines(found), -1, i -> openFound(words, found.get(i)));
    }

    /** "1 résultat", "2 résultats". */
    private static String results(int count) {
        return count + (count == 1 ? " résultat" : " résultats");
    }

    private String[] lines(List<Found> found) {
        String[] lines = new String[found.size()];
        for (int i = 0; i < lines.length; i++) {
            lines[i] = TableOfContents.titleOf(book.toc, book.pack.spine, found.get(i).chapter) + "\n" + found.get(i).snippet;
        }
        return lines;
    }

    private void openFound(String words, Found place) {
        seeking = BookSearch.fold(words);
        seekingNth = place.nth;
        leaveHere();
        load(place.chapter, place.fraction);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    /**
     * With KOReader's top menu open, up one level; with the bottom menu alone, it closes; else the panel closes, else
     * the last jump is undone.
     */
    @Override public void onBackPressed() {
        if (topMenu != null) topMenu.up();
        else if (layer != null) closeMenus();
        else backBelowTopMenu();
    }

    private void backBelowTopMenu() {
        if (menu.getVisibility() == View.VISIBLE) menu.setVisibility(View.GONE); else if (!goBack()) super.onBackPressed();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        web.destroy();
        closeBook();
        super.onDestroy();
    }

    private void closeBook() {
        SumiFiles.close(book);
    }

    // --- KOReader's menus

    /**
     * Opens KOReader's menus: the top one with the bottom one under it (KOReader's default), or the bottom one alone.
     * The top menu opens on the first tab for a tap on the left, the last on the right, the tab used last in the middle.
     */
    private void showMenus(float x, boolean withTop) {
        if (!menusCanOpen()) return;
        menu.setVisibility(View.GONE);
        layer = new MenuLayer(this, this::closeMenus);
        if (withTop) showTopMenu(x);
        showBottomMenu();
        root.addView(layer, new FrameLayout.LayoutParams(-1, -1));
    }

    /** Once the book is open, and not twice. */
    private boolean menusCanOpen() {
        return layer == null && book != null;
    }

    private void showBottomMenu() {
        ConfigMenu config = new ConfigMenu(new BookMenu(this, this).bottom(), store.configTab(key));
        bottomMenu = new BottomMenu(this, config, new BottomMenu.Listener() {
            @Override public void closed() {
                closeMenus();
            }

            @Override public TopMenu.Colours colours() {
                return menuColours();
            }
        });
        layer.bottom(bottomMenu, bottomMenu::swiped);
    }

    private void showTopMenu(float x) {
        TouchMenu touch = new TouchMenu(new BookMenu(this, this).tabs(),
                TopMenu.fit(this, root.getHeight() - Ui.dp(this, BottomMenu.MOST_DP)), store.menuTab(key));
        touch.show(MenuZone.tab(x, web.getWidth(), touch.remembered(), touch.tabCount()));
        topMenu = new TopMenu(this, touch, new TopMenu.Listener() {
            @Override public void closed() {
                closeMenus();
            }

            @Override public String clock() {
                Calendar now = Calendar.getInstance();
                return StatusBar.menuClock(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), battery());
            }

            @Override public String date() {
                return new java.text.SimpleDateFormat("EEEE d MMMM yyyy, HH:mm", Locale.FRENCH)
                        .format(new java.util.Date());
            }

            @Override public TopMenu.Colours colours() {
                return menuColours();
            }
        });
        layer.top(topMenu, topMenu::swiped);
    }

    /** The page's colours now: night may have come since the menus opened. */
    private TopMenu.Colours menuColours() {
        Comfort now = shown();
        return new TopMenu.Colours(now.background(Palette.BACKGROUND), now.text(Palette.LABEL),
                now.secondary(Palette.SECONDARY));
    }

    /** Both menus close together, as in KOReader; each keeps its tab for this book. */
    private void closeMenus() {
        if (topMenu != null) store.saveMenuTab(key, topMenu.remembered());
        store.saveConfigTab(key, bottomMenu.tab());
        root.removeView(layer);
        layer = null;
        topMenu = null;
        bottomMenu = null;
    }

    /** With the top menu open, the volume keys turn its pages. */
    @Override public boolean onKeyDown(int code, KeyEvent event) {
        if (topMenu == null) return super.onKeyDown(code, event);
        return topMenu.key(code) || super.onKeyDown(code, event);
    }

    @Override public void goToPage() {
        BookDialogs.askPageOrShare(this, pagesNow().total(), typed -> {
            if (!typed.isEmpty()) goToPlace(GoTo.where(typed, overall, book.sizes, pagesNow()));
        });
    }

    @Override public void skim() {
        askPlace();
    }

    @Override public boolean canGoBack() {
        return !trail.isEmpty();
    }

    @Override public boolean canGoForward() {
        return trail.hasAhead();
    }

    @Override public void forward() {
        BookPosition at = trail.forward(here());
        if (at != null) load(at.chapter, at.fraction);
    }

    @Override public ReaderSettings settings() {
        return settings;
    }

    @Override public Comfort comfortNow() {
        return comfort;
    }

    @Override public int statusMode() {
        return status;
    }

    @Override public void statusMode(int mode) {
        status = mode;
        store.saveStatus(mode);
        showStatus();
    }

    @Override public MenuActivation menuActivation() {
        return store.menuActivation();
    }

    @Override public void menuActivation(MenuActivation chosen) {
        store.saveMenuActivation(chosen);
    }

    @Override public boolean scrolling() {
        return scrolling;
    }

    /** The chapter is laid out again, at the same words, in the mode chosen. */
    @Override public void scrolling(boolean on) {
        scrolling = on;
        store.saveScrolling(on);
        relayout();
    }

    @Override public String timerLeft() {
        long left = timerEnd - System.currentTimeMillis();
        return left > 0 ? Durations.clock(left) : "";
    }

    @Override public void lookUpTyped() {
        BookDialogs.askLookUp(this, "Rechercher dans les dictionnaires", word -> {
            if (!word.isEmpty()) lookUp(word);
        });
    }

    @Override public void wikipediaTyped() {
        BookDialogs.askLookUp(this, "Recherche Wikipédia", word -> {
            if (!word.isEmpty()) WordActions.wikipedia(this, word);
        });
    }

    @Override public boolean hasLastSearch() {
        return lastFound != null;
    }

    @Override public void lastSearch() {
        if (lastFound != null) showFound(lastWords, lastFound);
    }

    /** As KOReader's « Infos sur le livre »: title, authors, file, folder, size, pages. */
    @Override public void bookInfo() {
        BookDialogs.text(this, "Infos sur le livre", "Titre : " + book.pack.title + "\nAuteurs : " + book.pack.author
                + "\nNom du fichier : " + file.getName() + "\nDossier : " + file.getParent()
                + "\nTaille : " + (file.length() + 1023) / 1024 + " Ko\nPages : " + pagesNow().total());
    }

    /** From SumiFlow's reading log only: KOReader's time is not in it. */
    @Override public void bookStats() {
        BookStats stats = BookStats.of(Streams.text(SumiFiles.log()), key, TimeZone.getDefault());
        BookDialogs.text(this, "Statistiques de lecture", TextUtils.join("\n", stats.lines(System.currentTimeMillis())));
    }
}
