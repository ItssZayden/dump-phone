package ch.dumbphone.player;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.PowerManager;
import java.io.IOException;

/** The system player: plays everything at normal speed (Android 4.4 cannot change it). */
final class MediaEngine implements Engine {
    private final MediaPlayer player = new MediaPlayer();

    MediaEngine(Context context, Runnable ended) {
        player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK);
        player.setOnCompletionListener(mp -> ended.run());
    }

    @Override public void open(String file) throws IOException {
        player.reset();
        player.setDataSource(file);
        player.prepare();
    }

    @Override public void seekTo(long ms) {
        player.seekTo((int) ms);
    }

    @Override public void start() {
        player.start();
    }

    @Override public void pause() {
        if (player.isPlaying()) player.pause();
    }

    @Override public long position() {
        return player.getCurrentPosition();
    }

    @Override public void setSpeed(float factor) {
        // MediaPlayer gained a speed only in Android 6.
    }

    @Override public void setVolume(float level) {
        player.setVolume(level, level);
    }

    @Override public void release() {
        player.release();
    }
}
