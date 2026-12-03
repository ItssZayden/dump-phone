package ch.dumbphone.player;

import android.app.IntentService;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import ch.dumbphone.core.podcast.EpisodeFiles;
import ch.dumbphone.core.podcast.Progress;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Downloads episodes one after the other, even when Onde is closed. Each file is written to
 * "name.part" and renamed when complete, so a half-downloaded episode never looks playable.
 */
public class DownloadService extends IntentService {
    private static final String EXTRA_URL = "url";
    private static final String EXTRA_FILE = "file";
    private static final int NOTIFICATION = 2;

    public DownloadService() {
        super("Téléchargements");
    }

    /**
     * Queues a download; an empty ".part" file marks it as pending right away. Queuing it again is
     * harmless (a finished file is skipped) and restarts a download the system killed halfway.
     */
    static void start(Context context, String url, File target) throws IOException {
        File part = partial(target);
        part.getParentFile().mkdirs();
        part.createNewFile();
        context.startService(new Intent(context, DownloadService.class)
                .putExtra(EXTRA_URL, url).putExtra(EXTRA_FILE, target.getPath()));
    }

    /** True while the file is being downloaded or waits in the queue. */
    static boolean isPending(File target) {
        return partial(target).exists();
    }

    private static File partial(File target) {
        return new File(target.getParentFile(), EpisodeFiles.partial(target.getName()));
    }

    @Override protected void onHandleIntent(Intent intent) {
        File target = new File(intent.getStringExtra(EXTRA_FILE));
        if (!target.exists()) fetch(intent, target);
    }

    private void fetch(Intent intent, File target) {
        File part = partial(target);
        try {
            download(intent.getStringExtra(EXTRA_URL), part, target.getName());
            part.renameTo(target);
        } catch (IOException e) {
            part.delete();
            notify(new Notification.Builder(this).setContentTitle("Échec du téléchargement")
                    .setContentText(target.getName() + " : " + e.getMessage()));
        }
    }

    private void download(String url, File part, String name) throws IOException {
        part.getParentFile().mkdirs();
        long[] length = new long[1];
        try (InputStream in = Net.open(this, url, length); OutputStream out = new FileOutputStream(part)) {
            copy(in, out, length[0], name);
        }
        nm().cancel(NOTIFICATION);
    }

    private void copy(InputStream in, OutputStream out, long total, String name) throws IOException {
        byte[] buffer = new byte[32 * 1024];
        long done = 0, lastShown = 0;
        for (int n = in.read(buffer); n > 0; n = in.read(buffer)) {
            out.write(buffer, 0, n);
            done += n;
            lastShown = showProgress(name, done, total, lastShown);
        }
    }

    /** Updates the notification about every megabyte; returns when it last did. */
    private long showProgress(String name, long done, long total, long lastShown) {
        if (done - lastShown < 1_000_000) return lastShown;
        notify(new Notification.Builder(this).setContentTitle("Téléchargement").setContentText(name)
                .setProgress(100, Progress.percent(done, total), total <= 0).setOngoing(true));
        return done;
    }

    private void notify(Notification.Builder builder) {
        nm().notify(NOTIFICATION, builder.setSmallIcon(android.R.drawable.stat_sys_download).build());
    }

    private NotificationManager nm() {
        return (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    }
}
