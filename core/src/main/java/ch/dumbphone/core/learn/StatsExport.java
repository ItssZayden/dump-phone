package ch.dumbphone.core.learn;

import ch.dumbphone.core.Days;

/**
 * The statistics as a table to open elsewhere (a spreadsheet): one line per day, with the cards known, the minutes
 * read, whether the goal was reached and whether a freeze covered the day. Semicolons, as French spreadsheets want.
 */
public final class StatsExport {
    public static final String FILE = "statistiques.csv";

    private StatsExport() {}

    public static String csv(LearnProgress progress) {
        StringBuilder text = new StringBuilder("date;cartes;minutes lues;objectif atteint;jour gelé\n");
        for (long day : progress.days()) {
            text.append(Days.date(day)).append(';').append(progress.cards(day)).append(';')
                    .append(progress.minutes(day)).append(';').append(yesNo(progress.lit(day))).append(';')
                    .append(yesNo(progress.frozen(day))).append('\n');
        }
        return text.toString();
    }

    private static String yesNo(boolean yes) {
        return yes ? "oui" : "non";
    }
}
