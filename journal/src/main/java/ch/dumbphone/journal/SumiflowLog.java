package ch.dumbphone.journal;

import android.os.Environment;
import ch.dumbphone.core.reader.ReadingLog;
import java.io.File;

/** SumiFlow's reading log on the SD card, read next to KOReader's statistics. */
final class SumiflowLog {
    private SumiflowLog() {}

    static File file() {
        return new File(Environment.getExternalStorageDirectory(), ReadingLog.FILE);
    }
}
