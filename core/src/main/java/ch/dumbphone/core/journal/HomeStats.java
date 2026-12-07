package ch.dumbphone.core.journal;

import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.WeekGoal;

/**
 * The home screen's line about the game: the streak with its flame, and today against the two daily goals, the
 * reading and the cards. Either goal reached lights the day.
 */
public final class HomeStats {
    /** True once a goal of the day is reached: the flame burns. */
    public final boolean lit;
    /** "12 jours", "1 jour" or "Pas de série". */
    public final String streak;
    /** "18 / 20 min  ·  3 / 20 cartes", or "Objectif atteint". */
    public final String today;
    /** Share of the nearest goal done, from 0 to 1. */
    public final double goal;
    /** "Lecture 18 / 20 min", for the reading's own bar. */
    public String reading;
    public double readShare;
    /** "Cartes 3 / 20", for the cards' own bar. */
    public String cards;
    public double cardShare;

    private HomeStats(boolean lit, String streak, String today, double goal) {
        this.lit = lit;
        this.streak = streak;
        this.today = today;
        this.goal = goal;
    }

    /** Each goal apart: what is done of it, at most the goal, and the share. */
    private HomeStats apart(long seconds, int readGoal, int cardsDone, int cardGoal) {
        reading = "Lecture " + Math.min(seconds / 60, readGoal) + " / " + readGoal + " min";
        readShare = ReadingGoal.fraction(seconds, readGoal);
        cards = "Cartes " + Math.min(cardsDone, cardGoal) + " / " + cardGoal;
        cardShare = Math.min(1.0, cardsDone / (double) cardGoal);
        return this;
    }

    public static HomeStats of(LearnProgress progress, long today, int cardGoal, int readGoal) {
        long seconds = progress.minutes(today) * 60L;
        boolean lit = progress.lit(today);
        String todayText = ReadingGoal.label(seconds, readGoal) + "  ·  " + progress.goalLabel(today, cardGoal);
        return new HomeStats(lit, WeekBars.counted(progress.streak(today), "Pas de série", "1 jour", " jours"),
                lit ? "Objectif atteint" : todayText,
                Math.max(ReadingGoal.fraction(seconds, readGoal), progress.goalShare(today, cardGoal)))
                .apart(seconds, readGoal, progress.cards(today), cardGoal);
    }

    /** "Semaine : 3 / 5 jours  ·  12 cartes à revoir"; the cards are left out when none is due. */
    public static String more(LearnProgress progress, long today, int weekGoal, int due) {
        String week = WeekGoal.label(progress, today, weekGoal);
        return due == 0 ? week : week + "  ·  " + WeekBars.counted(due, "", "1 carte", " cartes") + " à revoir";
    }
}

