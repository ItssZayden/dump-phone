package ch.dumbphone.player;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import ch.dumbphone.core.player.AudioTracks;
import ch.dumbphone.ui.Actions;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import sonic.Sonic;

/**
 * Plays a file faster or slower without changing the pitch of voices: the decoder turns it into raw
 * sound, Sonic stretches that, and an AudioTrack plays it. A worker thread does this while playing.
 * Everything else (open, seek, release) waits for the worker to stop first, so only one thread uses
 * the decoder at a time.
 */
final class SonicEngine implements Engine {
    private static final long WAIT_US = 10_000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<Integer, Runnable> signals = new HashMap<>();
    private final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
    private final Runnable ended;
    private final PowerManager.WakeLock wake;
    private float speed = 1f;
    private float volume = 1f;
    private MediaExtractor extractor;
    private MediaCodec codec;
    private ByteBuffer[] inputs;
    private ByteBuffer[] outputs;
    private Sonic sonic;
    private AudioTrack track;
    private int sampleRate;
    private int channels;
    private byte[] chunk = new byte[0];
    private byte[] out = new byte[0];
    private boolean inputDone;
    private Thread worker;
    private volatile boolean running;
    private volatile boolean finished;
    private volatile long mediaUs;

    SonicEngine(Context context, Runnable ended) {
        this.ended = ended;
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        wake = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Onde:vitesse");
        wake.setReferenceCounted(false);
        signals.put(MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED, () -> outputs = codec.getOutputBuffers());
        signals.put(MediaCodec.INFO_OUTPUT_FORMAT_CHANGED, this::formatChanged);
    }

    @Override public void open(String file) throws IOException {
        close();
        extractor = new MediaExtractor();
        extractor.setDataSource(file);
        MediaFormat format = selectAudio();
        codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
        codec.configure(format, null, null, 0);
        codec.start();
        inputs = codec.getInputBuffers();
        outputs = codec.getOutputBuffers();
        useFormat(format);
        restartAt(0);
    }

    private MediaFormat selectAudio() throws IOException {
        int index = AudioTracks.first(mimeTypes());
        if (index < 0) throw new IOException("aucune piste audio");
        extractor.selectTrack(index);
        return extractor.getTrackFormat(index);
    }

    private List<String> mimeTypes() {
        List<String> types = new ArrayList<>();
        for (int i = 0; i < extractor.getTrackCount(); i++) types.add(extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME));
        return types;
    }

    /** New sound settings: a fresh stretcher and a fresh speaker to match them. */
    private void useFormat(MediaFormat format) {
        sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
        channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
        sonic = newSonic();
        releaseTrack();
        track = newTrack();
        track.setStereoVolume(volume, volume);
    }

    private Sonic newSonic() {
        Sonic stretcher = new Sonic(sampleRate, channels);
        stretcher.setSpeed(speed);
        return stretcher;
    }

    private AudioTrack newTrack() {
        int layout = channels == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO;
        int min = AudioTrack.getMinBufferSize(sampleRate, layout, AudioFormat.ENCODING_PCM_16BIT);
        return new AudioTrack(AudioManager.STREAM_MUSIC, sampleRate, layout, AudioFormat.ENCODING_PCM_16BIT, min * 2,
                AudioTrack.MODE_STREAM);
    }

    private void restartAt(long us) {
        mediaUs = us;
        inputDone = false;
        finished = false;
    }

    @Override public void seekTo(long ms) {
        boolean wasPlaying = worker != null;
        stop();
        codec.flush();
        extractor.seekTo(ms * 1000, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
        track.flush();
        sonic = newSonic();
        restartAt(ms * 1000);
        if (wasPlaying) start();
    }

    @Override public void start() {
        if (worker != null) return;
        running = true;
        track.play();
        wake.acquire();
        worker = new Thread(this::pump, "Onde vitesse");
        worker.start();
    }

    @Override public void pause() {
        stop();
    }

    /** Waits for the worker to finish the sound it is writing, then silences the speaker. */
    private void stop() {
        Thread stopping = worker;
        if (stopping == null) return;
        running = false;
        join(stopping);
        worker = null;
        track.pause();
        wake.release();
    }

    private static void join(Thread thread) {
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override public long position() {
        return mediaUs / 1000;
    }

    @Override public void setSpeed(float factor) {
        speed = factor;
        if (sonic != null) sonic.setSpeed(factor);
    }

    @Override public void setVolume(float level) {
        volume = level;
        if (track != null) track.setStereoVolume(level, level);
    }

    @Override public void release() {
        close();
    }

    private void close() {
        stop();
        if (codec == null) return;
        codec.stop();
        codec.release();
        extractor.release();
        releaseTrack();
        codec = null;
    }

    private void releaseTrack() {
        if (track != null) track.release();
    }

    // ---- worker thread ----

    private void pump() {
        while (keepGoing()) step();
        announceEnd();
    }

    private boolean keepGoing() {
        return running && !finished;
    }

    private void step() {
        if (!inputDone) queueInput(codec.dequeueInputBuffer(WAIT_US));
        takeOutput(codec.dequeueOutputBuffer(info, WAIT_US));
    }

    private void queueInput(int index) {
        if (index >= 0) fill(index);
    }

    private void fill(int index) {
        int size = extractor.readSampleData(inputs[index], 0);
        if (size < 0) endInput(index); else queueSample(index, size);
    }

    private void endInput(int index) {
        codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
        inputDone = true;
    }

    private void queueSample(int index, int size) {
        codec.queueInputBuffer(index, 0, size, extractor.getSampleTime(), 0);
        extractor.advance();
    }

    private void takeOutput(int index) {
        if (index >= 0) play(index); else signal(index);
    }

    private void signal(int code) {
        Actions.run(signals, code);
    }

    /** Some decoders say their real rate only once they start, e.g. AAC that doubles it. */
    private void formatChanged() {
        useFormat(codec.getOutputFormat());
        track.play();
    }

    private void play(int index) {
        int size = info.size;
        chunk = atLeast(chunk, size);
        ByteBuffer sound = outputs[index];
        sound.position(info.offset);
        sound.limit(info.offset + size);
        sound.get(chunk, 0, size);
        sound.clear();
        codec.releaseOutputBuffer(index, false);
        mediaUs = Math.max(mediaUs, info.presentationTimeUs);
        sonic.writeBytesToStream(chunk, size);
        speak();
        endIfLast();
    }

    private void speak() {
        int bytes = sonic.samplesAvailable() * channels * 2;
        out = atLeast(out, bytes);
        track.write(out, 0, sonic.readBytesFromStream(out, bytes));
    }

    private void endIfLast() {
        if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) == 0) return;
        sonic.flushStream();
        speak();
        finished = true;
    }

    private static byte[] atLeast(byte[] buffer, int size) {
        return buffer.length >= size ? buffer : new byte[size];
    }

    private void announceEnd() {
        if (finished) main.post(this::reachedEnd);
    }

    /** On the main thread; ignored when another file was opened, or the file sought, meanwhile. */
    private void reachedEnd() {
        if (!finished) return;
        stop();
        ended.run();
    }
}
