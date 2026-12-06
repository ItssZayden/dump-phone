package ch.dumbphone.player;

import android.content.Context;
import android.os.Environment;
import ch.dumbphone.core.player.Episode;
import ch.dumbphone.core.player.Listened;
import ch.dumbphone.core.podcast.AutoDownload;
import ch.dumbphone.core.podcast.EpisodeFiles;
import ch.dumbphone.core.podcast.Feed;
import ch.dumbphone.core.podcast.FeedItem;
import ch.dumbphone.core.podcast.Subscription;
import ch.dumbphone.core.podcast.Subscriptions;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.List;
import ch.dumbphone.ui.Streams;

/**
 * Onde's podcasts, all on the SD card under Podcasts/: the subscriptions list, one folder per show with
 * its last fetched feed (.feed.xml) and its downloaded episodes.
 */
final class Podcasts {
    private static final String FEED = ".feed.xml";

    private Podcasts() {}

    static File root() {
        return new File(Environment.getExternalStorageDirectory(), "Podcasts");
    }

    private static File listFile() {
        return new File(root(), ".abonnements.txt");
    }

    /** The AntennaPod export already on the phone, used once to start the list. */
    private static File antennaPodExport() {
        return new File(Environment.getExternalStorageDirectory(), "Download/podcasts.opml");
    }

    static List<Subscription> subscriptions() {
        if (!listFile().exists()) importFromAntennaPod();
        return Subscriptions.decode(Streams.text(listFile()));
    }

    private static void importFromAntennaPod() {
        try (InputStream opml = new FileInputStream(antennaPodExport())) {
            save(Subscriptions.fromOpml(opml));
        } catch (IOException noExport) {
            save(Collections.<Subscription>emptyList());
        }
    }

    static void subscribe(Subscription added) {
        save(Subscriptions.add(subscriptions(), added));
    }

    static void unsubscribe(Subscription removed) {
        save(Subscriptions.remove(subscriptions(), removed.url));
    }

    private static void save(List<Subscription> subs) {
        try {
            write(listFile(), Subscriptions.encode(subs).getBytes("UTF-8"));
        } catch (IOException e) {
            throw new IllegalStateException("Podcasts/ n'est pas accessible en écriture", e);
        }
    }

    static File folder(Subscription sub) {
        return new File(root(), EpisodeFiles.safe(sub.title));
    }

    /** Downloads the feed again, keeps it, and takes the show's title from it. */
    static void refresh(Context context, Subscription sub) throws IOException {
        long[] length = new long[1];
        byte[] feed;
        try (InputStream in = Net.open(context, sub.url, length)) {
            feed = Streams.readAll(in);
        }
        String title = Feed.parse(new ByteArrayInputStream(feed)).title;
        Subscription named = new Subscription(title == null ? sub.title : title, sub.url);
        write(new File(folder(named), FEED), feed);
        save(Subscriptions.retitle(subscriptions(), sub.url, named.title));
    }

    /** Refreshes every show; returns how many feeds could not be fetched or read. */
    static int refreshAll(Context context) {
        int failures = 0;
        for (Subscription show : subscriptions()) failures += refreshOne(context, show);
        return failures;
    }

    /** 1 when the feed could not be fetched or read, else 0; the reason goes to the log. */
    static int refreshOne(Context context, Subscription show) {
        try {
            refresh(context, show);
            return 0;
        } catch (IOException | RuntimeException e) {
            android.util.Log.w("Onde", "Flux non actualisé : " + show.url, e);
            return 1;
        }
    }

    /** With the option on, queues each show's new episodes of the week (see {@link AutoDownload}). */
    static void downloadNew(Context context, Positions positions) {
        if (!positions.autoDownload()) return;
        long now = System.currentTimeMillis();
        for (Subscription show : subscriptions()) queueNew(context, positions, show, now);
    }

    private static void queueNew(Context context, Positions positions, Subscription show, long now) {
        for (FeedItem item : AutoDownload.pick(episodes(show), now, item -> isKnown(positions, show, item))) {
            queue(context, show, item);
        }
    }

    /** On the phone, waiting in the queue, or heard (it may have been deleted since). */
    private static boolean isKnown(Positions positions, Subscription show, FeedItem item) {
        File file = episodeFile(show, item);
        return file.exists() || DownloadService.isPending(file)
                || positions.finishedAt(Episode.key(file.getParentFile().getName(), file.getName())) != 0;
    }

    private static void queue(Context context, Subscription show, FeedItem item) {
        try {
            DownloadService.start(context, item.url, episodeFile(show, item));
        } catch (IOException e) {
            android.util.Log.w("Onde", "Épisode pas mis en attente : " + item.url, e);
        }
    }

    /** With the option on, removes episodes heard to the end more than seven days ago. */
    static void deleteOldListened(Positions positions, List<Episode> episodes) {
        long now = System.currentTimeMillis();
        boolean on = positions.autoDelete();
        for (Episode e : episodes) deleteIfOld(e, on, positions.finishedAt(Episode.key(e.show, e.fileName)), now);
    }

    private static void deleteIfOld(Episode episode, boolean on, long finishedAt, long now) {
        if (Listened.shouldDelete(on, finishedAt, now)) new File(episode.path).delete();
    }

    /** Episodes from the last fetched feed; none until the first refresh. */
    static List<FeedItem> episodes(Subscription sub) {
        try (InputStream in = new FileInputStream(new File(folder(sub), FEED))) {
            return Feed.parse(in).items;
        } catch (IOException notFetchedYet) {
            return Collections.emptyList();
        }
    }

    static File episodeFile(Subscription sub, FeedItem item) {
        return new File(folder(sub), EpisodeFiles.fileName(item.title, item.url));
    }

    private static void write(File file, byte[] bytes) throws IOException {
        file.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
        }
    }
}
