package ch.dumbphone.core.learn;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class RecordsTest {
    private static final long T = 20_000;

    @Test public void theRecordsSayTheBestStreakThePointsTheCardsAndTheTimeRead() {
        LearnProgress p = LearnProgress.EMPTY.read(Collections.singletonMap(T, 1500L), 20).answered(T, Grade.GOOD, 20);
        assertEquals(Arrays.asList(
                "Meilleure série", "1 jour",
                "Points", "260",
                "Cartes connues", "1",
                "Lecture en tout", "1 h 05"), Records.of(p, 3900));
    }

    @Test public void beforeAnythingTheRecordsAreEmptyButSaid() {
        assertEquals(Arrays.asList(
                "Meilleure série", "Pas encore",
                "Points", "0",
                "Cartes connues", "0",
                "Lecture en tout", "0 min"), Records.of(LearnProgress.EMPTY, 0));
    }
}
