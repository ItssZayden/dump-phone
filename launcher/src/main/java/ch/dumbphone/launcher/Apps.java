package ch.dumbphone.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.CountDownTimer;
import android.widget.Button;
import ch.dumbphone.core.launcher.AppEntry;
import ch.dumbphone.core.launcher.FirstRun;
import ch.dumbphone.core.launcher.HomeLayout;
import ch.dumbphone.ui.Palette;
import java.util.ArrayList;
import java.util.List;

/** Reads the installed apps and opens them, with a pause before distracting ones. */
final class Apps {
    private static final int PAUSE_SECONDS = 10;

    private Apps() {}

    static List<AppEntry> installed(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<AppEntry> apps = new ArrayList<>();
        for (ResolveInfo info : pm.queryIntentActivities(main, 0)) {
            apps.add(new AppEntry(info.loadLabel(pm).toString(), info.activityInfo.packageName,
                    info.activityInfo.name));
        }
        return apps;
    }

    static HomeLayout layout(Context context, Store store) {
        List<AppEntry> installed = installed(context);
        store.seedIfNew(installed);
        return HomeLayout.of(installed, store.pins(), store.hidden(), context.getPackageName());
    }

    static void open(Activity activity, AppEntry app) {
        if (FirstRun.isSlowed(app.packageName)) {
            askToWait(activity, app);
        } else {
            start(activity, app);
        }
    }

    private static void start(Activity activity, AppEntry app) {
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(app.packageName, app.className))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        activity.startActivity(intent);
    }

    /** A short breath before a distracting app: the Open button unlocks after the countdown. */
    private static void askToWait(final Activity activity, final AppEntry app) {
        final AlertDialog dialog = new AlertDialog.Builder(activity, Palette.dialogTheme())
                .setTitle(app.label)
                .setMessage("Respirez. Avez-vous vraiment besoin de l'ouvrir ?")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Ouvrir", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        start(activity, app);
                    }
                })
                .create();
        dialog.show();
        final Button open = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
        open.setEnabled(false);
        new CountDownTimer(PAUSE_SECONDS * 1000L, 1000) {
            @Override public void onTick(long left) {
                open.setText("Ouvrir (" + (left / 1000 + 1) + ")");
            }

            @Override public void onFinish() {
                open.setText("Ouvrir");
                open.setEnabled(true);
            }
        }.start();
    }
}
