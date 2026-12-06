package ch.dumbphone.core.player;

import ch.dumbphone.core.Durations;

/**
 * When a book or podcast stops by itself: after some minutes, with the sound fading out over the last thirty
 * seconds, or at the end of the chapter. Times are counted on the phone's clock since it started.
 */
public final class SleepTimer {
    public static final String[] LABELS = {"Désactivé", "15 min", "30 min", "45 min", "1 h", "Fin du chapitre"};
    public static final SleepTimer OFF = new SleepTimer(0, false);
    private static final long[] MINUTES = {0, 15, 30, 45, 60};
    private static final long FADE_MS = 30_000;

    /** When the sound stops; 0 when no time is set. */
    private final long end;
    public final boolean atChapterEnd;

    private SleepTimer(long end, boolean atChapterEnd) {
        this.end = end;
        this.atChapterEnd = atChapterEnd;
    }

    /** The timer for the {@code which}th of {@link #LABELS}, chosen at {@code now}. */
    public static SleepTimer chosen(int which, long now) {
        if (which == MINUTES.length) return new SleepTimer(0, true);
        return which == 0 ? OFF : new SleepTimer(now + MINUTES[which] * 60_000, false);
    }

    public boolean isOn() {
        return end != 0 || atChapterEnd;
    }

    /** The time left; 0 when off or at the end of the chapter, which have no time (their end is 0). */
    public long remaining(long now) {
        return Math.max(0, end - now);
    }

    public boolean due(long now) {
        return end != 0 && now >= end;
    }

    /** 1 is the full sound; it falls to 0 over the last thirty seconds. */
    public float volume(long now) {
        if (end == 0) return 1f;
        return Math.min(FADE_MS, remaining(now)) / (float) FADE_MS;
    }

    /** "Minuteur", "Fin du chapitre", or "Arrêt dans 12 min" (a started minute counts whole). */
    public String label(long now) {
        if (atChapterEnd) return LABELS[MINUTES.length];
        return end == 0 ? "Minuteur" : "Arrêt dans " + Durations.human(remaining(now) / 1000 + 59);
    }
}
