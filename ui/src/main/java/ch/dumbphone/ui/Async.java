package ch.dumbphone.ui;

import android.os.Handler;
import android.os.Looper;

/** Runs slow work off the main thread and hands the result back to it. */
public final class Async {
    public interface Work<T> {
        T run();
    }

    public interface Then<T> {
        void accept(T result);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Async() {}

    public static <T> void load(final Work<T> work, final Then<T> then) {
        new Thread(new Runnable() {
            @Override public void run() {
                final T result = work.run();
                MAIN.post(new Runnable() {
                    @Override public void run() {
                        then.accept(result);
                    }
                });
            }
        }).start();
    }
}
