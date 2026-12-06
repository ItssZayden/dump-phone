package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class StatsExportTest {
    private static final long DEC_1 = 20_788;
    private static final String HEADER = "date;cartes;minutes lues;objectif atteint;jour gelé\n";

    @Test public void oneLinePerDayWithCardsReadingAGoalOrAFreezeInOrder() {
        LearnProgress progress = LearnProgress.parse("gel\t" + (DEC_1 + 3) + "\n"
                + "lu\t" + (DEC_1 + 1) + "\t15\n"
                + "jour\t" + DEC_1 + "\t12\t1\n"
                + "jour\t" + (DEC_1 + 1) + "\t3\t0\n"
                + "lu\t" + (DEC_1 + 5) + "\t40\n");
        assertEquals(HEADER
                + "2026-12-01;12;0;oui;non\n"
                + "2026-12-02;3;15;non;non\n"
                + "2026-12-04;0;0;non;oui\n"
                + "2026-12-06;0;40;non;non\n", StatsExport.csv(progress));
    }

    @Test public void withNothingDoneOnlyTheHeader() {
        assertEquals(HEADER, StatsExport.csv(LearnProgress.EMPTY));
    }

    @Test public void theFileHasAFixedName() {
        assertEquals("statistiques.csv", StatsExport.FILE);
    }
}
