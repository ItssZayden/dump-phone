package ch.dumbphone.sumiflow;

import android.os.SystemClock;
import ch.dumbphone.core.reader.ReadTimer;
import ch.dumbphone.core.reader.ReadingLog;

/** Times each page; when the page changes, the time spent on it goes to the reading log. */
final class ReadingClock {
    private long shownAt = SystemClock.elapsedRealtime();
    private long shownWall = System.currentTimeMillis() / 1000;

    void restart() {
        shownAt = SystemClock.elapsedRealtime();
        shownWall = System.currentTimeMillis() / 1000;
    }

    /**
     * Logs the page that just ends, unless it was only a glance, and starts timing the next one. Returns the seconds
     * logged: 0 for a glance.
     */
    int stop(String key, double progress) {
        int seconds = ReadTimer.seconds(SystemClock.elapsedRealtime() - shownAt);
        if (seconds > 0) SumiFiles.append(SumiFiles.log(), ReadingLog.readLine(key, shownWall, seconds, progress));
        restart();
        return seconds;
    }
}
