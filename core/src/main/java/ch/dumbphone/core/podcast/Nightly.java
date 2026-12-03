package ch.dumbphone.core.podcast;

import java.util.Calendar;
import java.util.TimeZone;

/** Podcasts refresh at night, when the phone sits on its Wi-Fi and nobody listens. */
public final class Nightly {
    private static final int HOUR = 3;

    private Nightly() {}

    /** The next 03:00 local time after {@code now}. */
    public static long nextRun(long now, TimeZone zone) {
        Calendar run = Calendar.getInstance(zone);
        run.setTimeInMillis(now);
        run.set(Calendar.HOUR_OF_DAY, HOUR);
        run.set(Calendar.MINUTE, 0);
        run.set(Calendar.SECOND, 0);
        run.set(Calendar.MILLISECOND, 0);
        if (run.getTimeInMillis() <= now) run.add(Calendar.DAY_OF_MONTH, 1);
        return run.getTimeInMillis();
    }
}
