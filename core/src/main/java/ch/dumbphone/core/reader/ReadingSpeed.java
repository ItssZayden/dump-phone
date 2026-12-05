package ch.dumbphone.core.reader;

/** How long a page of this book takes, on average, from the pages the reading log kept. Never changed in place. */
public final class ReadingSpeed {
    /** Seconds a page takes before any page of the book was read. */
    public static final int USUAL = 45;
    private static final String TAB = "\t";

    private final long seconds;
    private final int pages;

    private ReadingSpeed(long seconds, int pages) {
        this.seconds = seconds;
        this.pages = pages;
    }

    /** The pages SumiFlow logged for the book kept under {@code key}. */
    public static ReadingSpeed of(String log, String key) {
        ReadingSpeed speed = new ReadingSpeed(0, 0);
        for (String line : String.valueOf(log).split("\n")) speed = speed.read(secondsOf(line.split(TAB), key));
        return speed;
    }

    /** A "read" line of the book: its seconds; any other line: 0. */
    private static int secondsOf(String[] f, String key) {
        if (f.length != 5 || !f[0].equals("read") || !f[1].equals(key)) return 0;
        try {
            return Integer.parseInt(f[3]);
        } catch (NumberFormatException unreadable) {
            return 0;
        }
    }

    /** One more page read in {@code pageSeconds}; a glance (0) changes nothing. */
    public ReadingSpeed read(int pageSeconds) {
        return pageSeconds > 0 ? new ReadingSpeed(seconds + pageSeconds, pages + 1) : this;
    }

    public int secondsPerPage() {
        return pages == 0 ? USUAL : (int) Math.round(seconds / (double) pages);
    }
}
