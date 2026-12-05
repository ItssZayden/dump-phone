package ch.dumbphone.core.learn;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The game around the cards: points, the cards known each day, the days whose goal was reached (the streak, with
 * its flame), and the streak freezes, which each save the streak over one missed day. Never changed in place.
 */
public final class LearnProgress {
    public static final LearnProgress EMPTY =
            new LearnProgress(0, 0, new TreeMap<Long, Integer>(), new TreeSet<Long>(), new TreeSet<Long>());
    private static final int POINTS_PER_FREEZE = 500;
    private static final int MOST_FREEZES = 2;

    public final int points;
    /** Freezes in reserve. */
    public final int freezes;
    private final Map<Long, Integer> cards;
    /** Days whose goal was reached; a day stays reached when the goal is raised later. */
    private final Set<Long> reached;
    /** Missed days a freeze covered: they keep the streak without adding to it. */
    private final Set<Long> frozen;

    private LearnProgress(int points, int freezes, Map<Long, Integer> cards, Set<Long> reached, Set<Long> frozen) {
        this.points = points;
        this.freezes = freezes;
        this.cards = cards;
        this.reached = reached;
        this.frozen = frozen;
    }

    /** A card was answered on {@code day}, the daily goal being {@code goal} cards. A forgotten card changes nothing. */
    public LearnProgress answered(long day, Grade grade, int goal) {
        if (grade == Grade.AGAIN) return this;
        Map<Long, Integer> counted = new TreeMap<>(cards);
        counted.put(day, cards(day) + 1);
        Set<Long> met = new TreeSet<>(reached);
        if (counted.get(day) >= goal) met.add(day);
        int earned = points + grade.points;
        boolean freezeEarned = earned / POINTS_PER_FREEZE > points / POINTS_PER_FREEZE;
        return new LearnProgress(earned, Math.min(MOST_FREEZES, freezes + (freezeEarned ? 1 : 0)), counted, met, frozen);
    }

    /** The daily goal became {@code goal} on {@code day}: the day is reached at once when its cards already make it. */
    public LearnProgress goalChanged(long day, int goal) {
        if (cards(day) < goal) return this;
        Set<Long> met = new TreeSet<>(reached);
        met.add(day);
        return new LearnProgress(points, freezes, cards, met, frozen);
    }

    /** Cards known on {@code day}. */
    public int cards(long day) {
        Integer count = cards.get(day);
        return count == null ? 0 : count;
    }

    /** True once the day's goal is reached: the flame burns. */
    public boolean lit(long day) {
        return reached.contains(day);
    }

    /** Days in a row whose goal was reached, up to today or yesterday; frozen days join them without counting. */
    public int streak(long today) {
        long day = lit(today) ? today : today - 1;
        int count = 0;
        while (reached.contains(day) || frozen.contains(day)) {
            if (reached.contains(day)) count++;
            day--;
        }
        return count;
    }

    /**
     * Called when a day starts: the days missed since the last one reached are covered by freezes, when there
     * are enough of them to save the streak; else none is spent.
     */
    public LearnProgress settled(long today) {
        long last = lastKept(today);
        long missed = today - 1 - last;
        if (last < 0 || missed > freezes) return this;
        Set<Long> covered = new TreeSet<>(frozen);
        for (long day = last + 1; day < today; day++) covered.add(day);
        return new LearnProgress(points, freezes - (int) missed, cards, reached, covered);
    }

    /** The last day before today that was reached or frozen (only past days are frozen); -1 when there is none. */
    private long lastKept(long today) {
        long last = -1;
        for (long day : reached) last = day < today ? Math.max(last, day) : last;
        for (long day : frozen) last = Math.max(last, day);
        return last;
    }

    public String goalLabel(long day, int goal) {
        return cards(day) >= goal ? "Objectif atteint" : cards(day) + " / " + goal + " cartes";
    }

    /** From 0 to 1. */
    public double goalShare(long day, int goal) {
        return Math.min(1.0, cards(day) / (double) goal);
    }

    // --- kept as text

    /** One line per fact: "points n", "gels n", "jour day cards reached", "gel day", tab-separated. */
    public String format() {
        StringBuilder text = new StringBuilder("points\t" + points + "\ngels\t" + freezes + "\n");
        for (Map.Entry<Long, Integer> e : cards.entrySet()) {
            text.append("jour\t").append(e.getKey()).append('\t').append(e.getValue()).append('\t')
                    .append(reached.contains(e.getKey()) ? 1 : 0).append('\n');
        }
        for (long day : frozen) text.append("gel\t").append(day).append('\n');
        return text.toString();
    }

    /** Lines that cannot be read are left out. */
    public static LearnProgress parse(String text) {
        Reader reader = new Reader();
        for (String line : text.split("\n")) reader.take(line.split("\t"));
        return new LearnProgress(reader.points, reader.freezes, reader.cards, reader.reached, reader.frozen);
    }

    private static final class Reader {
        int points;
        int freezes;
        final Map<Long, Integer> cards = new TreeMap<>();
        final Set<Long> reached = new TreeSet<>();
        final Set<Long> frozen = new TreeSet<>();

        void take(String[] parts) {
            try {
                read(parts);
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException unreadable) {
                // the line is left out
            }
        }

        private void read(String[] parts) {
            switch (parts[0]) {
                case "points": points = Integer.parseInt(parts[1]); break;
                case "gels": freezes = Integer.parseInt(parts[1]); break;
                case "gel": frozen.add(Long.parseLong(parts[1])); break;
                case "jour": day(Long.parseLong(parts[1]), Integer.parseInt(parts[2]), parts[3]); break;
                default: break;
            }
        }

        private void day(long day, int count, String wasReached) {
            cards.put(day, count);
            if ("1".equals(wasReached)) reached.add(day);
        }
    }
}
