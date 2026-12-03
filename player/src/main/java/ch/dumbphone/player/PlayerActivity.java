package ch.dumbphone.player;

import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.Durations;
import ch.dumbphone.core.player.Audiobook;
import ch.dumbphone.core.player.Chapter;
import ch.dumbphone.core.player.Position;
import ch.dumbphone.ui.ArtView;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.RoundButton;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.util.Locale;

/**
 * Now playing: a typographic cover, the scrubber, and three buttons. Opens a book or episode
 * ({@link #EXTRA_PATH}), a music queue ({@link #EXTRA_SONGS}), or, with neither, whatever is playing.
 * Books skip -15/+30 s; music skips songs and adds shuffle and repeat.
 */
public class PlayerActivity extends ThemedActivity {
    static final String EXTRA_PATH = "path";
    static final String EXTRA_SONGS = "songs";
    static final String EXTRA_TITLES = "titles";
    static final String EXTRA_INDEX = "index";
    static final String EXTRA_NAME = "name";
    static final String EXTRA_ARTIST = "artist";
    static final String EXTRA_SHUFFLE = "shuffle";
    private static final long[] SLEEP_MINUTES = {0, 15, 30, 45, 60};
    private static final String[] SLEEP_LABELS = {"Désactivé", "15 min", "30 min", "45 min", "1 h"};

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            showState();
            main.postDelayed(this, 500);
        }
    };
    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            service = ((PlaybackService.Local) binder).service();
            starter.run();
        }

        @Override public void onServiceDisconnected(ComponentName name) {
            service = null;
        }
    };

    private PlaybackService service;
    /** What to do once the service is bound: open the book, start the queue, or show what plays. */
    private Runnable starter;
    /** Book folder or episode file; null for music. */
    private String path;
    private TextView chapterTitle, bookRemaining, elapsed, left, timer, coverAuthor, coverTitle, chaptersButton;
    private TextView shuffleButton, repeatButton, speedButton;
    private View musicBar;
    private Scrubber scrubber;
    private ArtView art;
    private int coverPx;
    /** File whose picture the cover shows or is loading; the picture changes with the chapter or song. */
    private String artPath;
    private RoundButton playPause, back, forward;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        path = getIntent().getStringExtra(EXTRA_PATH);
        starter = getIntent().hasExtra(EXTRA_SONGS) ? this::loadQueue : bookStarter();
        setContentView(buildScreen());
    }

    private Runnable bookStarter() {
        return path == null ? this::showPlaying : this::loadBook;
    }

    @Override protected void onStart() {
        super.onStart();
        bindService(new Intent(this, PlaybackService.class), connection, BIND_AUTO_CREATE);
    }

    @Override protected void onStop() {
        main.removeCallbacks(refresh);
        unbindService(connection);
        service = null;
        super.onStop();
    }

    private void loadBook() {
        Async.load(() -> Library.open(Metadata.full(this), path), this::bookLoaded);
    }

    private void bookLoaded(Audiobook book) {
        if (service == null) return; // the screen closed while the book was loading
        service.open(book, path);
        showPlaying();
    }

    private void loadQueue() {
        Intent intent = getIntent();
        Async.load(() -> Audiobook.music(intent.getStringExtra(EXTRA_NAME), intent.getStringExtra(EXTRA_ARTIST),
                Library.songs(Metadata.full(this), intent.getStringArrayExtra(EXTRA_SONGS), intent.getStringArrayExtra(EXTRA_TITLES))), this::queueLoaded);
    }

    private void queueLoaded(Audiobook queue) {
        if (service == null) return;
        service.setShuffle(getIntent().getBooleanExtra(EXTRA_SHUFFLE, false));
        service.playQueue(queue, getIntent().getIntExtra(EXTRA_INDEX, 0));
        showPlaying();
    }

    /** Shows the service's current book, if any; the home card opens the player this way. */
    private void showPlaying() {
        Audiobook book = book();
        if (book == null) return;
        configure(book);
        main.post(refresh);
    }

    private View buildScreen() {
        LinearLayout root = Ui.column(this);
        int side = Ui.dp(this, 24);
        root.setPadding(side, Ui.dp(this, 14), side, Ui.dp(this, 16));
        root.addView(backButton());
        root.addView(Ui.gap(this, 10));
        coverPx = coverSize(side);
        root.addView(cover(), new LinearLayout.LayoutParams(-1, coverPx));
        root.addView(Ui.gap(this, 22));
        root.addView(nowPlaying(), Ui.matchWidth());
        root.addView(Ui.gap(this, 14));
        root.addView(controls(), Ui.matchWidth());
        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));
        musicBar = musicBar();
        root.addView(musicBar, Ui.matchWidth());
        root.addView(bottomBar(), Ui.matchWidth());
        return root;
    }

    private int coverSize(int sidePadding) {
        int width = getResources().getDisplayMetrics().widthPixels - 2 * sidePadding;
        return (int) (width * 0.72f);
    }

    private View backButton() {
        TextView back = Ui.text(this, "‹  Onde", 17, Font.REGULAR, Palette.ACCENT);
        back.setPadding(0, Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        back.setOnClickListener(v -> finish());
        return back;
    }

    /** The file's own picture when it has one, else the title set in type. */
    private View cover() {
        FrameLayout frame = new FrameLayout(this);
        frame.addView(typeCover(), new FrameLayout.LayoutParams(-1, -1));
        art = new ArtView(this, Ui.dp(this, 22));
        frame.addView(art, new FrameLayout.LayoutParams(-1, -1));
        return frame;
    }

    private View typeCover() {
        LinearLayout cover = Ui.column(this);
        cover.setBackground(Ui.rounded(Palette.CARD, Ui.dp(this, 22)));
        int pad = Ui.dp(this, 22);
        cover.setPadding(pad, pad, pad, pad);
        coverAuthor = Ui.text(this, "", 13, Font.MEDIUM, Palette.ACCENT);
        cover.addView(coverAuthor);
        View spacer = new View(this);
        cover.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));
        coverTitle = Ui.text(this, "", 30, Font.BOLD, Palette.LABEL);
        coverTitle.setLineSpacing(Ui.dp(this, 2), 1f);
        coverTitle.setMaxLines(4);
        coverTitle.setEllipsize(TextUtils.TruncateAt.END);
        cover.addView(coverTitle);
        return cover;
    }

    /** Fits the screen to what is open: a book or episode, or a music queue. */
    private void configure(Audiobook book) {
        coverAuthor.setText(book.author.toUpperCase(Locale.FRENCH));
        coverTitle.setText(book.name);
        if (book.isMusic()) configureMusic(); else configureBook(book);
    }

    private void configureMusic() {
        back.showPrevious();
        forward.showNext();
        chaptersButton.setText("File d'attente");
        chaptersButton.setVisibility(View.VISIBLE);
        musicBar.setVisibility(View.VISIBLE);
        speedButton.setVisibility(View.GONE);
    }

    private void configureBook(Audiobook book) {
        back.showLabel("-15");
        forward.showLabel("+30");
        chaptersButton.setText("Chapitres");
        chaptersButton.setVisibility(book.chapters().size() > 1 ? View.VISIBLE : View.INVISIBLE);
        musicBar.setVisibility(View.GONE);
        speedButton.setVisibility(View.VISIBLE);
    }

    private View nowPlaying() {
        LinearLayout box = Ui.column(this);
        chapterTitle = Ui.text(this, " ", 19, Font.MEDIUM, Palette.LABEL);
        chapterTitle.setSingleLine(true);
        chapterTitle.setEllipsize(TextUtils.TruncateAt.END);
        bookRemaining = Ui.text(this, " ", 14, Font.REGULAR, Palette.SECONDARY);
        bookRemaining.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
        scrubber = new Scrubber(this);
        scrubber.setListener(this::seekWithinChapter);
        LinearLayout times = new LinearLayout(this);
        elapsed = Ui.text(this, "0:00", 12, Font.MEDIUM, Palette.SECONDARY);
        left = Ui.text(this, "-0:00", 12, Font.MEDIUM, Palette.SECONDARY);
        left.setGravity(Gravity.END);
        times.addView(elapsed, new LinearLayout.LayoutParams(0, -2, 1f));
        times.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(chapterTitle, Ui.matchWidth());
        box.addView(bookRemaining);
        box.addView(scrubber, Ui.matchWidth());
        box.addView(times, Ui.matchWidth());
        return box;
    }

    private View controls() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        back = RoundButton.skip(this, 64);
        back.showLabel("-15");
        playPause = RoundButton.playPause(this, 84);
        forward = RoundButton.skip(this, 64);
        forward.showLabel("+30");
        back.setOnClickListener(v -> command(() -> service.previous()));
        playPause.setOnClickListener(v -> command(() -> service.toggle()));
        forward.setOnClickListener(v -> command(() -> service.next()));
        row.addView(back);
        row.addView(spaced(playPause));
        row.addView(forward);
        return row;
    }

    /** Runs a player command once the service is there, then redraws at once. */
    private void command(Runnable action) {
        if (book() != null) action.run();
        showState();
    }

    private View spaced(View view) {
        LinearLayout.LayoutParams margins = new LinearLayout.LayoutParams(-2, -2);
        int gap = Ui.dp(this, 30);
        margins.setMargins(gap, 0, gap, 0);
        view.setLayoutParams(margins);
        return view;
    }

    private View musicBar() {
        LinearLayout bar = new LinearLayout(this);
        shuffleButton = barButton("Aléatoire");
        shuffleButton.setOnClickListener(v -> command(() -> service.toggleShuffle()));
        repeatButton = barButton("");
        repeatButton.setGravity(Gravity.END);
        repeatButton.setOnClickListener(v -> command(() -> service.cycleRepeat()));
        bar.addView(shuffleButton, new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(repeatButton, new LinearLayout.LayoutParams(0, -2, 1f));
        bar.setVisibility(View.GONE);
        return bar;
    }

    private View bottomBar() {
        LinearLayout bar = new LinearLayout(this);
        chaptersButton = barButton("Chapitres");
        chaptersButton.setOnClickListener(v -> showChapters());
        speedButton = barButton("1×");
        speedButton.setGravity(Gravity.CENTER);
        speedButton.setOnClickListener(v -> command(() -> service.cycleSpeed()));
        timer = barButton("Minuteur");
        timer.setGravity(Gravity.END);
        timer.setOnClickListener(v -> showSleepChoices());
        bar.addView(chaptersButton, new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(speedButton, new LinearLayout.LayoutParams(-2, -2));
        bar.addView(timer, new LinearLayout.LayoutParams(0, -2, 1f));
        return bar;
    }

    private TextView barButton(String label) {
        TextView button = Ui.text(this, label, 15, Font.MEDIUM, Palette.SECONDARY);
        int pad = Ui.dp(this, 12);
        button.setPadding(pad, pad, pad, pad);
        button.setBackground(Ui.pressable(this));
        return button;
    }

    /** The open book, or null until the service is bound and the book loaded. */
    private Audiobook book() {
        return service == null ? null : service.book();
    }

    private void showState() {
        Audiobook book = book();
        if (book == null) return;
        Position at = service.position();
        Chapter chapter = book.chapters().get(at.chapter);
        showArt(chapter.fileName);
        chapterTitle.setText(book.chapterTitle(at.chapter));
        bookRemaining.setText(book.status(at));
        scrubber.show((float) book.chapterFraction(at));
        elapsed.setText(Durations.clock(at.offsetMs));
        left.setText("-" + Durations.clock(Math.max(0, chapter.durationMs - at.offsetMs)));
        playPause.setPlaying(service.isPlaying());
        showTimer(service.sleepRemaining());
        showMusicModes();
        speedButton.setText(service.speed().label);
    }

    private void showArt(final String file) {
        if (file.equals(artPath)) return;
        artPath = file;
        Async.load(() -> CoverArt.read(file, coverPx), picture -> artLoaded(file, picture));
    }

    /** A picture that arrives after the song changed again is dropped. */
    private void artLoaded(String file, Bitmap picture) {
        if (file.equals(artPath)) art.show(picture);
    }

    private void showMusicModes() {
        shuffleButton.setTextColor(service.isShuffled() ? Palette.ACCENT : Palette.SECONDARY);
        repeatButton.setText(service.repeat().label);
    }

    private void showTimer(long remainingMs) {
        if (remainingMs == 0) {
            timer.setText("Minuteur");
            timer.setTextColor(Palette.SECONDARY);
            return;
        }
        timer.setText("Arrêt dans " + Durations.human(remainingMs / 1000 + 59));
        timer.setTextColor(Palette.ACCENT);
    }

    private void seekWithinChapter(float fraction) {
        Audiobook book = book();
        if (book == null) return;
        Position at = service.position();
        long duration = book.chapters().get(at.chapter).durationMs;
        service.seekBy((long) (duration * fraction) - at.offsetMs);
    }

    private void showChapters() {
        Audiobook book = book();
        if (book == null) return;
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle(chaptersButton.getText())
                .setSingleChoiceItems(book.chapterTitles(), service.position().chapter, (d, which) -> {
                    service.jumpTo(which);
                    d.dismiss();
                })
                .show();
    }

    private void showSleepChoices() {
        if (service == null) return;
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Arrêter la lecture dans")
                .setItems(SLEEP_LABELS, (d, which) -> {
                    service.sleepIn(SLEEP_MINUTES[which] * 60_000);
                    showState();
                })
                .show();
    }
}
