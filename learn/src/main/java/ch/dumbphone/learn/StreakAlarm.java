package ch.dumbphone.learn;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import ch.dumbphone.core.Days;
import ch.dumbphone.core.learn.StreakReminder;
import java.util.TimeZone;

/**
 * The evening reminder: an alarm at 20 h each day; a notification says when the streak is not yet kept today and
 * how many cards are due, and a touch opens Apprendre. The alarm is planned again at each reminder,
 * after the phone starts, and each time the home screen opens.
 */
public class StreakAlarm extends BroadcastReceiver {
    private static final String ACTION = "ch.dumbphone.learn.STREAK";
    private static final int NOTIFICATION = 20;

    /** The next reminder, at 20 h today when it is still to come, else tomorrow; it replaces the one planned. */
    public static void plan(Context context) {
        long now = System.currentTimeMillis();
        int offset = TimeZone.getDefault().getOffset(now) / 1000;
        long at = Days.nextAt(now / 1000, offset, StreakReminder.HOUR) * 1000;
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarms.setExact(AlarmManager.RTC_WAKEUP, at, PendingIntent.getBroadcast(context, 0,
                new Intent(context, StreakAlarm.class).setAction(ACTION), PendingIntent.FLAG_UPDATE_CURRENT));
    }

    /** The alarm, or the phone that started: the next reminder is planned; only the alarm may remind. */
    @Override public void onReceive(Context context, Intent intent) {
        plan(context);
        if (!ACTION.equals(intent.getAction())) return;
        PendingResult result = goAsync();
        new Thread(() -> {
            remind(context);
            result.finish();
        }).start();
    }

    /** Off the main thread: the game reads the reading journal, and every deck is read for the cards due. */
    private static void remind(Context context) {
        String[] note = StreakReminder.note(LearnStore.game(context), LearnStore.today(), LearnStore.due());
        if (note != null) show(context, note[0], note[1]);
    }

    private static void show(Context context, String title, String text) {
        Intent learn = new Intent(context, LearnActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Notification note = new Notification.Builder(context)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(PendingIntent.getActivity(context, 0, learn, PendingIntent.FLAG_UPDATE_CURRENT))
                .setAutoCancel(true)
                .build();
        ((NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE)).notify(NOTIFICATION, note);
    }
}
