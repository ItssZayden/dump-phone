package ch.dumbphone.core.learn;

import ch.dumbphone.core.Durations;
import ch.dumbphone.core.journal.WeekBars;
import java.util.Arrays;
import java.util.List;

/** The statistics' records: the best streak, the points, the cards known and the time read, as name and value. */
public final class Records {
    private Records() {}

    /** Names and values one after the other; {@code secondsRead} is all the time read. */
    public static List<String> of(LearnProgress progress, long secondsRead) {
        return Arrays.asList(
                "Meilleure série", WeekBars.counted(progress.best(), "Pas encore", "1 jour", " jours"),
                "Points", String.valueOf(progress.points),
                "Cartes connues", String.valueOf(progress.cardsKnown()),
                "Lecture en tout", Durations.human(secondsRead));
    }
}
