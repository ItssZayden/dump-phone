package ch.dumbphone.launcher;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.Days;
import ch.dumbphone.core.launcher.AppEntry;
import ch.dumbphone.core.launcher.HomeLayout;
import ch.dumbphone.core.launcher.HomeQuote;
import ch.dumbphone.core.launcher.QuoteMarkup;
import ch.dumbphone.core.launcher.Quotes;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.learn.LearnActivity;
import ch.dumbphone.learn.StatsActivity;
import ch.dumbphone.learn.StreakAlarm;
import ch.dumbphone.ui.Actions;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.ChevronView;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.FontSpan;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * Home screen: the quote, the reading streak, five pinned apps. Swipe up for all apps, right for Onde,
 * left for Apprendre; long press the quote to change it.
 */
public class HomeActivity extends ThemedActivity {
    /** Onde: reading journal and listening, to the right of home. */
    static final String ONDE = "ch.dumbphone.player";

    private final Map<Swipe, Runnable> swipes = new EnumMap<>(Swipe.class);
    private Store store;
    private TextView quote, author;
    private LinearLayout pinned;
    private NowPlayingCard nowPlaying;
    private StreakLine streak;
    private List<Quotes.Quote> daily;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        daily = readQuotes();
        setContentView(buildScreen());
        bindSwipes();
        StreakAlarm.plan(this);
    }

    private void bindSwipes() {
        swipes.put(Swipe.UP, () -> open(new Intent(this, DrawerActivity.class), Slides.UP, Slides.STAY));
        swipes.put(Swipe.RIGHT, this::openOnde);
        swipes.put(Swipe.LEFT, () -> open(new Intent(this, LearnActivity.class), Slides.FROM_RIGHT, Slides.TO_LEFT));
    }

    @Override protected boolean onSwipe(Swipe swipe) {
        Actions.run(swipes, swipe);
        return true;
    }

    private void openOnde() {
        Intent onde = getPackageManager().getLaunchIntentForPackage(ONDE);
        if (onde != null) open(onde, Slides.FROM_LEFT, Slides.TO_RIGHT);
    }

    private void open(Intent intent, int enter, int exit) {
        startActivity(intent);
        overridePendingTransition(enter, exit);
    }

    private View buildScreen() {
        LinearLayout root = Ui.column(this);
        int side = Ui.dp(this, 20);
        root.setPadding(side, Ui.dp(this, 28), side, 0);
        root.addView(clock("HH:mm", 48, Palette.LABEL));
        root.addView(Ui.gap(this, 4));
        root.addView(clock("EEEE d MMMM", 14, Palette.SECONDARY));
        quote = Ui.text(this, "", 24, Font.REGULAR, Palette.LABEL);
        quote.setLineSpacing(Ui.dp(this, 3), 1f);
        quote.setPadding(0, Ui.dp(this, 28), 0, 0);
        quote.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                QuoteEditor.show(HomeActivity.this, store, new Runnable() {
                    @Override public void run() {
                        showQuote();
                    }
                });
                return true;
            }
        });
        author = Ui.text(this, "", 12, Font.MEDIUM, Palette.ACCENT);
        author.setPadding(0, Ui.dp(this, 10), 0, 0);
        root.addView(quote, Ui.matchWidth());
        root.addView(author);
        root.addView(spacer());
        streak = new StreakLine(this, () -> StatsActivity.open(this));
        root.addView(streak, Ui.matchWidth());
        root.addView(Ui.gap(this, 10));
        nowPlaying = new NowPlayingCard(this);
        root.addView(nowPlaying, Ui.matchWidth());
        root.addView(Ui.gap(this, 16));
        pinned = new LinearLayout(this);
        root.addView(pinned, Ui.matchWidth());
        root.addView(allAppsButton(), Ui.matchWidth());
        return root;
    }

    /** The time or the date, kept up to date by the system. */
    private View clock(String format, float sp, int color) {
        TextClock clock = new TextClock(this);
        clock.setFormat24Hour(format);
        clock.setFormat12Hour(format);
        clock.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, sp);
        clock.setTypeface(Font.REGULAR.typeface(this));
        clock.setTextColor(color);
        clock.setIncludeFontPadding(false);
        return clock;
    }

    private View spacer() {
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(1, 0, 1f));
        return spacer;
    }

    private View allAppsButton() {
        LinearLayout button = Ui.column(this);
        button.setGravity(Gravity.CENTER_HORIZONTAL);
        button.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 14));
        button.addView(new ChevronView(this, Palette.SECONDARY));
        TextView words = Ui.text(this, "Toutes les apps", 12, Font.REGULAR, Palette.SECONDARY);
        words.setGravity(Gravity.CENTER);
        button.addView(words, Ui.matchWidth());
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                onSwipe(Swipe.UP);
            }
        });
        return button;
    }

    @Override protected void onResume() {
        super.onResume();
        showQuote();
        showPinned();
        streak.refresh();
        nowPlaying.attach();
        Async.load(Backups::saveIfDue, this::backedUp);
    }

    /** The daily backup works quietly: only a failure is said. */
    private void backedUp(String failure) {
        if (failure != null) Toast.makeText(this, failure, Toast.LENGTH_LONG).show();
    }

    @Override protected void onPause() {
        nowPlaying.detach();
        super.onPause();
    }

    private void showQuote() {
        long now = System.currentTimeMillis();
        long day = Days.localDay(now / 1000, TimeZone.getDefault().getOffset(now) / 1000);
        Quotes.Quote today = HomeQuote.choose(store.quote(), daily, day);
        quote.setText(styled(QuoteMarkup.parse(today.text)));
        quote.setTextSize(store.quoteSize().sp * 0.8f);
        author.setText(today.author);
        author.setVisibility(today.author.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** Makes a fresh span for each styled part: a span object can mark only one range. */
    private interface SpanMaker {
        Object make();
    }

    private Map<QuoteMarkup.Style, SpanMaker> spanMakers() {
        Map<QuoteMarkup.Style, SpanMaker> makers = new EnumMap<>(QuoteMarkup.Style.class);
        makers.put(QuoteMarkup.Style.BOLD, () -> new FontSpan(Font.BOLD.typeface(this)));
        makers.put(QuoteMarkup.Style.ITALIC, () -> new StyleSpan(Typeface.ITALIC));
        makers.put(QuoteMarkup.Style.ACCENT, () -> new ForegroundColorSpan(Palette.ACCENT));
        return makers;
    }

    /** The quote with its **bold**, _italic_ and *accent* parts. */
    private CharSequence styled(QuoteMarkup markup) {
        Map<QuoteMarkup.Style, SpanMaker> makers = spanMakers();
        SpannableString text = new SpannableString(markup.text);
        for (QuoteMarkup.Span span : markup.spans) {
            text.setSpan(makers.get(span.style).make(), span.start, span.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return text;
    }

    /** The pinned apps side by side, each a letter tile over its name. Onde and Apprendre are a swipe away. */
    private void showPinned() {
        pinned.removeAllViews();
        for (AppEntry app : Apps.layout(this, store).pinned()) addTile(app.label, () -> Apps.open(this, app));
        for (int i = pinned.getChildCount(); i < HomeLayout.MAX_PINNED; i++) addTile("", null);
    }

    /** An empty name keeps an empty place, so the tiles keep one width. */
    private void addTile(String label, Runnable open) {
        LinearLayout tile = Ui.column(this);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        pinned.addView(tile, new LinearLayout.LayoutParams(0, -2, 1f));
        if (open == null) return;
        tile.setBackground(Ui.pressable(this));
        tile.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        tile.addView(Ui.letterTile(this, label, false));
        TextView name = Ui.text(this, label, 11, Font.REGULAR, Palette.LABEL);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(0, Ui.dp(this, 4), 0, 0);
        name.setGravity(Gravity.CENTER);
        tile.addView(name, Ui.matchWidth());
        tile.setOnClickListener(v -> open.run());
    }

    @Override public void onBackPressed() {
        // Home is the bottom of the stack: Back has nowhere to go.
    }

    private List<Quotes.Quote> readQuotes() {
        try (InputStream in = getResources().openRawResource(R.raw.quotes)) {
            return Quotes.read(in);
        } catch (IOException e) {
            throw new IllegalStateException("quotes.txt ships with the app", e);
        }
    }
}
