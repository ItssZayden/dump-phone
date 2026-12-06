package ch.dumbphone.player;

import java.io.IOException;

/** What plays one audio file: the system player, or the decoder that can change speed. */
interface Engine {
    /** Stops what played and loads {@code file}, paused at its start. */
    void open(String file) throws IOException;

    void seekTo(long ms);

    void start();

    /** Does nothing when already paused, or when the file has ended. */
    void pause();

    long position();

    /** 1 is normal speed; the system player ignores it. */
    void setSpeed(float factor);

    /** 1 is the full sound, 0 silence. */
    void setVolume(float level);

    void release();
}
