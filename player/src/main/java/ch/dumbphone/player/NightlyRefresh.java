package ch.dumbphone.player;

import android.app.AlarmManager;
import android.app.IntentService;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import ch.dumbphone.core.podcast.Nightly;
import java.util.TimeZone;

/**
 * Refreshes the podcasts at 03:00, only on Wi-Fi, then downloads the new episodes of the week. The alarm is set again after each run and after the
 * phone restarts. The receiver wakes up; the service does the network work off the main thread.
 */
public class NightlyRefresh extends BroadcastReceiver {
    /** Sets the alarm for the next 03:00; setting it again replaces it. */
    static void schedule(Context context) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent wake = PendingIntent.getBroadcast(context, 0, new Intent(context, NightlyRefresh.class),
                PendingIntent.FLAG_UPDATE_CURRENT);
        alarms.set(AlarmManager.RTC_WAKEUP, Nightly.nextRun(System.currentTimeMillis(), TimeZone.getDefault()), wake);
    }

    /** Both the alarm and the phone's start land here. */
    @Override public void onReceive(Context context, Intent intent) {
        schedule(context);
        context.startService(new Intent(context, Work.class));
    }

    /** The refresh itself; quietly skipped away from Wi-Fi, so no mobile data is spent. */
    public static class Work extends IntentService {
        public Work() {
            super("Actualisation nocturne");
        }

        @Override protected void onHandleIntent(Intent intent) {
            if (!onWifi(this)) return;
            Podcasts.refreshAll(this);
            Podcasts.downloadNew(this, new Positions(this));
        }

        private static boolean onWifi(Context context) {
            NetworkInfo net = ((ConnectivityManager) context.getSystemService(CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
            return net != null && isConnectedWifi(net);
        }

        private static boolean isConnectedWifi(NetworkInfo net) {
            return net.getType() == ConnectivityManager.TYPE_WIFI && net.isConnected();
        }
    }
}
