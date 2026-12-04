package ch.dumbphone.core.journal;

/** The home screen's line about reading: the streak with its flame, and today's time against the daily goal. */
public final class HomeStats {
    /** True once something was read today: the flame burns. */
    public final boolean lit;
    /** "12 jours", "1 jour" or "Pas de série". */
    public final String streak;
    /** "18 / 20 min", or "Objectif atteint". */
    public final String today;
    /** Share of the daily goal done, from 0 to 1. */
    public final double goal;

    private HomeStats(boolean lit, String streak, String today, double goal) {
        this.lit = lit;
        this.streak = streak;
        this.today = today;
        this.goal = goal;
    }

    /** {@code summary} is null before any reading. */
    public static HomeStats of(JournalSummary summary, int goalMinutes) {
        long seconds = summary == null ? 0 : summary.todaySeconds;
        int days = summary == null ? 0 : summary.streakDays;
        return new HomeStats(seconds > 0, WeekBars.counted(days, "Pas de série", "1 jour", " jours"),
                ReadingGoal.label(seconds, goalMinutes), ReadingGoal.fraction(seconds, goalMinutes));
    }
}
