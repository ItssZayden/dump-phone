package ch.dumbphone.player;

import android.app.Application;
import ch.dumbphone.sumiflow.Online;

/** Starts before any screen, even a book reopened by Android: SumiFlow gets Onde's network (for Wikipédia). */
public final class OndeApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        Online.use(url -> Net.open(this, url, new long[1]));
    }
}
