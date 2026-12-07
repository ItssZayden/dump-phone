package ch.dumbphone.launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import ch.dumbphone.core.launcher.AppEntry;
import ch.dumbphone.core.launcher.FirstRun;
import ch.dumbphone.core.launcher.HomeLayout;
import java.util.ArrayList;
import java.util.List;

/** Reads the installed apps and opens them, with a pause before distracting ones. */
final class Apps {
    static final int PAUSE_SECONDS = 10;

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
            PauseActivity.show(activity, app);
        } else {
            start(activity, app);
        }
    }

    static void start(Activity activity, AppEntry app) {
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(app.packageName, app.className))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        activity.startActivity(intent);
    }
}
