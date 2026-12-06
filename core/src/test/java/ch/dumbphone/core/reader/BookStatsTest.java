package ch.dumbphone.core.reader;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.TimeZone;
import org.junit.Test;

public class BookStatsTest {
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    /** 2026-12-01 10:00 UTC. */
    private static final long DEC_1 = 1_796_119_200L;
    private static final long DAY = 86_400L;

    private static String log() {
        return ReadingLog.bookLine("a.epub", "A", "X")
                + ReadingLog.readLine("a.epub", DEC_1, 60, 0.10)
                + ReadingLog.readLine("a.epub", DEC_1 + 100, 0, 0.10)
                + ReadingLog.readLine("autre.epub", DEC_1, 999, 0.5)
                + ReadingLog.readLine("a.epub", DEC_1 + DAY, 120, 0.15)
                + "read\ta.epub\tx\t1\t0.2\n"
                + ReadingLog.readLine("a.epub", DEC_1 + 3 * DAY, 3600, 0.20);
    }

    @Test public void theBookAloneIsCounted() {
        BookStats stats = BookStats.of(log(), "a.epub", UTC);
        assertEquals(3780, stats.seconds);
        assertEquals(3, stats.pages);
        assertEquals(3, stats.days);
        assertEquals(0.20, stats.progress, 1e-9);
    }

    @Test public void theLinesSayTimePagesDaysAndTheEnd() {
        // 10 % more in 3 days of reading, over 4 days: 80 % left at 2,5 % a day is 32 days after Dec 4
        assertEquals(Arrays.asList("Temps de lecture : 1 h 03", "Pages lues : 3 · 21 min par page",
                "Jours de lecture : 3, depuis le 1 déc.", "Lu : 20 %", "Fin estimée : vers le 5 janv."),
                BookStats.of(log(), "a.epub", UTC).lines((DEC_1 + 3 * DAY) * 1000));
    }

    @Test public void withoutProgressThereIsNoEnd() {
        String log = ReadingLog.readLine("b.epub", DEC_1, 30, 0.4) + ReadingLog.readLine("b.epub", DEC_1 + 60, 40, 0.4);
        assertEquals(Arrays.asList("Temps de lecture : 1 min", "Pages lues : 2 · 35 s par page",
                "Jours de lecture : 1, depuis le 1 déc.", "Lu : 40 %", "Fin estimée : pas encore assez de lecture"),
                BookStats.of(log, "b.epub", UTC).lines(DEC_1 * 1000));
    }

    @Test public void aBookNeverReadSaysSo() {
        assertEquals(Arrays.asList("Pas encore de lecture dans SumiFlow"), BookStats.of(log(), "rien", UTC).lines(0));
        assertEquals(Arrays.asList("Pas encore de lecture dans SumiFlow"), BookStats.of(null, "rien", UTC).lines(0));
    }
}
