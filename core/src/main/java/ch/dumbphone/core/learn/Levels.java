package ch.dumbphone.core.learn;

/** Levels from points: each level asks for a hundred points more than the one before (100, 200, 300…). */
public final class Levels {
    private Levels() {}

    /** The points at which {@code level} starts: 0, 100, 300, 600… */
    private static int floor(int level) {
        return 50 * level * (level - 1);
    }

    public static int level(int points) {
        int level = 1;
        while (floor(level + 1) <= points) level++;
        return level;
    }

    /** How far through the current level, from 0 to 1. */
    public static double share(int points) {
        int level = level(points);
        return (points - floor(level)) / (double) (floor(level + 1) - floor(level));
    }

    public static String toNext(int points) {
        return floor(level(points) + 1) - points + " points encore";
    }

    /** "640 / 1000 pts": the points against where the next level starts. */
    public static String points(int points) {
        return points + " / " + floor(level(points) + 1) + " pts";
    }

    /** "Niveau 4 · 2 gels". */
    public static String title(int points, int freezes) {
        String gels = freezes == 0 ? "aucun gel" : freezes + (freezes == 1 ? " gel" : " gels");
        return "Niveau " + level(points) + " · " + gels;
    }
}
