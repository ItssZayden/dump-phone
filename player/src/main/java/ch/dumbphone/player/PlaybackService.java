package ch.dumbphone.player;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import ch.dumbphone.core.NowPlaying;
import ch.dumbphone.core.music.Queue;
import ch.dumbphone.core.music.Repeat;
import ch.dumbphone.core.player.Audiobook;
import ch.dumbphone.core.player.Chapter;
import ch.dumbphone.core.player.Position;
import ch.dumbphone.core.player.SleepTimer;
import ch.dumbphone.core.player.Speed;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Plays one book, episode or music queue at a time, keeps going with the screen off, remembers where
 * books stopped, and tells the home screen what it plays.
 */
public class PlaybackService extends Service implements AudioManager.OnAudioFocusChangeListener {
    private static final int NOTIFICATION = 1;
    private static final long TICK_MS = 1000;
    private static final long BOOK_BACK_MS = -15_000;
    private static final long BOOK_FORWARD_MS = 30_000;

    final class Local extends Binder {
        PlaybackService service() {
            return PlaybackService.this;
        }
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::onTick;
    private final Map<String, Runnable> commands = new HashMap<>();
    private final BroadcastReceiver noisy = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            pause(); // headphones unplugged
        }
    };

    /** The system player, or the Sonic one while a book or podcast plays at another speed. */
    private Engine engine;
    private boolean stretching;
    private Positions positions;
    private Audiobook book;
    /** A music queue in the order it was chosen, to come back to when shuffle is turned off. */
    private Audiobook unshuffled;
    /** The folder or file the book was opened from, so the notification can reopen it; null for music. */
    private String source;
    private int chapter;
    private SleepTimer sleep = SleepTimer.OFF;
    private boolean shuffle;
    private Repeat repeat = Repeat.OFF;
    /** True between play() and pause(): the receiver is registered and the service is in the foreground. */
    private boolean active;

    @Override public void onCreate() {
        super.onCreate();
        positions = new Positions(this);
        engine = new MediaEngine(this, this::chapterEnded);
        commands.put(NowPlaying.ACTION_TOGGLE, this::toggle);
        commands.put(NowPlaying.ACTION_NEXT, this::next);
        commands.put(NowPlaying.ACTION_PREVIOUS, this::previous);
        commands.put(NowPlaying.ACTION_REPORT, this::reportOrStop);
    }

    @Override public IBinder onBind(Intent intent) {
        return new Local();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        Runnable command = commands.get(actionOf(intent));
        if (command != null) command.run();
        return START_NOT_STICKY;
    }

    private static String actionOf(Intent intent) {
        return intent == null ? null : intent.getAction();
    }

    Audiobook book() {
        return book;
    }

    /** Loads a book or episode at its saved position, without starting playback. */
    void open(Audiobook next, String path) {
        if (isOpen(next)) return;
        switchTo(next, path);
        load(positions.of(next));
    }

    /** Plays a music queue from {@code index}, shuffled if shuffle is on. */
    void playQueue(Audiobook queue, int index) {
        switchTo(queue, null);
        unshuffled = queue;
        load(new Position(index, 0));
        applyShuffle();
        play();
    }

    private void switchTo(Audiobook next, String path) {
        pause();
        book = next;
        source = path;
    }

    private boolean isOpen(Audiobook next) {
        return book != null && book.title.equals(next.title);
    }

    boolean isPlaying() {
        return active;
    }

    boolean isShuffled() {
        return shuffle;
    }

    Repeat repeat() {
        return repeat;
    }

    Position position() {
        return new Position(chapter, engine.position());
    }

    void toggle() {
        if (isPlaying()) pause(); else play();
    }

    void seekBy(long deltaMs) {
        moveTo(book.seek(position(), deltaMs));
    }

    void jumpTo(int index) {
        moveTo(new Position(index, 0));
    }

    /** Next song for music; thirty seconds ahead for books and podcasts. */
    void next() {
        if (book.isMusic()) jumpTo(Queue.next(chapter, book.chapters().size())); else seekBy(BOOK_FORWARD_MS);
    }

    /** Previous song (or back to the start of this one) for music; fifteen seconds back otherwise. */
    void previous() {
        if (book.isMusic()) jumpTo(Queue.previous(chapter, engine.position())); else seekBy(BOOK_BACK_MS);
    }

    /** Takes effect with the next queue: the songs that start playing. */
    void setShuffle(boolean on) {
        shuffle = on;
    }

    void toggleShuffle() {
        shuffle = !shuffle;
        applyShuffle();
    }

    void cycleRepeat() {
        repeat = repeat.next();
    }

    /** Reorders the queue around the song that is playing; the song itself goes on uninterrupted. */
    private void applyShuffle() {
        Chapter playing = book.chapters().get(chapter);
        int[] order = shuffle ? Queue.shuffled(unshuffled.chapters().size(), indexIn(unshuffled, playing), new Random())
                : Queue.inOrder(unshuffled.chapters().size());
        book = reordered(order);
        chapter = indexIn(book, playing);
    }

    private Audiobook reordered(int[] order) {
        List<Chapter> songs = new ArrayList<>();
        for (int i : order) songs.add(unshuffled.chapters().get(i));
        return Audiobook.music(unshuffled.name, unshuffled.author, songs);
    }

    private static int indexIn(Audiobook queue, Chapter song) {
        return queue.chapters().indexOf(song);
    }

    /** The {@code which}th of {@link SleepTimer#LABELS}; the sound comes back in full. */
    void sleepWith(int which) {
        sleep = SleepTimer.chosen(which, SystemClock.elapsedRealtime());
        engine.setVolume(1f);
    }

    String sleepLabel() {
        return sleep.label(SystemClock.elapsedRealtime());
    }

    boolean sleepIsOn() {
        return sleep.isOn();
    }

    /** Loading a new chapter resets the player, so sound resumes only if a session is active. */
    private void moveTo(Position target) {
        if (target.chapter == chapter) engine.seekTo(target.offsetMs); else load(target);
        resumeIfActive();
        save();
    }

    private void resumeIfActive() {
        if (active) engine.start();
    }

    Speed speed() {
        return positions.speed(book);
    }

    /** Next speed for this book or show; the chapter reopens where it was, in the engine that suits. */
    void cycleSpeed() {
        positions.setSpeed(book, speed().next());
        Position at = position();
        load(at);
        resumeIfActive();
    }

    private void load(Position at) {
        chapter = at.chapter;
        useEngine(wantsStretch());
        engine.setSpeed(speed().factor);
        try {
            engine.open(book.chapters().get(chapter).fileName);
        } catch (IOException e) {
            throw new IllegalStateException("chapter file vanished: " + book.chapters().get(chapter), e);
        }
        engine.seekTo(at.offsetMs);
        report();
    }

    private void useEngine(boolean stretch) {
        if (stretch == stretching) return;
        engine.release();
        engine = newEngine(stretch);
        stretching = stretch;
    }

    /** Music always plays at normal speed. */
    private boolean wantsStretch() {
        return !book.isMusic() && speed() != Speed.X1;
    }

    private Engine newEngine(boolean stretch) {
        return stretch ? new SonicEngine(this, this::chapterEnded) : new MediaEngine(this, this::chapterEnded);
    }

    private void play() {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        int granted = audio.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        if (granted != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
        registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        startService(new Intent(this, PlaybackService.class));
        engine.start();
        active = true;
        startForeground(NOTIFICATION, notification());
        handler.post(tick);
        report();
    }

    /** Ends a playing session; also used after the last chapter, when the player has already stopped. */
    private void pause() {
        if (!active) return;
        active = false;
        silence();
        unregisterReceiver(noisy);
        handler.removeCallbacks(tick);
        stopForeground(true);
        save();
        report();
    }

    private void silence() {
        engine.pause();
    }

    private void onTick() {
        save();
        long now = SystemClock.elapsedRealtime();
        engine.setVolume(sleep.volume(now));
        if (sleep.due(now)) {
            sleepEnds();
            return;
        }
        handler.postDelayed(tick, TICK_MS);
    }

    /** The timer is used once; the next play has the full sound. */
    private void sleepEnds() {
        sleep = SleepTimer.OFF;
        pause();
        engine.setVolume(1f);
    }

    private void save() {
        positions.save(book, position());
    }

    /** Books and podcasts stop after their last chapter; music follows the repeat mode. */
    private void chapterEnded() {
        int next = effectiveRepeat().after(chapter, book.chapters().size());
        if (next < 0) {
            pause();
            return;
        }
        load(new Position(next, 0));
        if (sleep.atChapterEnd) {
            sleepEnds();
            return;
        }
        engine.start();
        startForeground(NOTIFICATION, notification());
    }

    private Repeat effectiveRepeat() {
        return book.isMusic() ? repeat : Repeat.OFF;
    }

    @Override public void onAudioFocusChange(int change) {
        if (change != AudioManager.AUDIOFOCUS_GAIN) pause();
    }

    /** Tells the home screen's card what plays. */
    private void report() {
        Intent state = new Intent(NowPlaying.ACTION_STATE).setPackage(NowPlaying.LAUNCHER_PACKAGE)
                .putExtra(NowPlaying.EXTRA_LOADED, book != null)
                .putExtra(NowPlaying.EXTRA_PLAYING, active);
        if (book != null) describe(state);
        sendBroadcast(state, NowPlaying.PERMISSION);
    }

    private void describe(Intent state) {
        state.putExtra(NowPlaying.EXTRA_TITLE, book.chapterTitle(chapter))
                .putExtra(NowPlaying.EXTRA_SUBTITLE, book.isMusic() ? book.author : book.name);
    }

    /** Answers the home screen; a service started only to answer, with nothing loaded, ends at once. */
    private void reportOrStop() {
        report();
        if (book == null) stopSelf();
    }

    private Notification notification() {
        Intent open = new Intent(this, PlayerActivity.class).putExtra(PlayerActivity.EXTRA_PATH, source);
        PendingIntent show = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(book.chapterTitle(chapter))
                .setContentText(book.isMusic() ? book.author : book.name)
                .setContentIntent(show)
                .addAction(android.R.drawable.ic_media_previous, "", command(NowPlaying.ACTION_PREVIOUS, 1))
                .addAction(android.R.drawable.ic_media_pause, "", command(NowPlaying.ACTION_TOGGLE, 2))
                .addAction(android.R.drawable.ic_media_next, "", command(NowPlaying.ACTION_NEXT, 3))
                .setOngoing(true)
                .build();
    }

    private PendingIntent command(String action, int requestCode) {
        return PendingIntent.getService(this, requestCode, new Intent(this, PlaybackService.class).setAction(action), 0);
    }

    @Override public void onDestroy() {
        pause();
        engine.release();
        super.onDestroy();
    }
}
