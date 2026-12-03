package ch.dumbphone.core.music;

import java.util.Random;

/** Orders of a play queue, and where the skip buttons lead. */
public final class Queue {
    /** After this long into a track, "previous" restarts it instead of going back. */
    private static final long RESTART_AFTER_MS = 3_000;

    private Queue() {}

    public static int[] inOrder(int size) {
        int[] order = new int[size];
        for (int i = 0; i < size; i++) order[i] = i;
        return order;
    }

    /** A random order that starts with {@code first}, so the chosen song plays now. */
    public static int[] shuffled(int size, int first, Random random) {
        int[] order = inOrder(size);
        order[first] = 0;
        order[0] = first;
        for (int i = size - 1; i > 1; i--) swap(order, i, 1 + random.nextInt(i));
        return order;
    }

    private static void swap(int[] order, int i, int j) {
        int kept = order[i];
        order[i] = order[j];
        order[j] = kept;
    }

    public static int next(int index, int size) {
        return (index + 1) % size;
    }

    public static int previous(int index, long offsetMs) {
        if (offsetMs > RESTART_AFTER_MS) return index;
        return Math.max(0, index - 1);
    }
}
