package ch.dumbphone.player;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.Durations;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.player.Episode;
import ch.dumbphone.core.player.Listened;
import ch.dumbphone.core.podcast.EpisodeState;
import ch.dumbphone.core.podcast.FeedItem;
import ch.dumbphone.core.podcast.Subscription;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** One show: its episodes from the last refresh. Tap to download, then tap to listen; long press to delete. */
public class ShowActivity extends ThemedActivity {
    static final String EXTRA_URL = "url";
    static final String EXTRA_TITLE = "title";
    private static final long REFRESH_MS = 3000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private Subscription show;
    private Positions positions;
    private LinearLayout list;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        positions = new Positions(this);
        show = new Subscription(getIntent().getStringExtra(EXTRA_TITLE), getIntent().getStringExtra(EXTRA_URL));
        exitWith(Slides.FROM_LEFT, Slides.TO_RIGHT);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(backButton());
        TextView title = Ui.largeTitle(this, show.title);
        title.setTextSize(28);
        page.addView(title);
        list = Ui.column(this);
        page.addView(list, Ui.matchWidth());
        page.addView(Ui.gap(this, 20));
        page.addView(unsubscribeButton(), Ui.matchWidth());
    }

    @Override protected void onShow() {
        tick();
    }

    @Override protected void onPause() {
        main.removeCallbacks(tick);
        super.onPause();
    }

    /** Redraws every few seconds so downloads turn into "Écouter" by themselves. */
    private void tick() {
        Async.load(() -> Podcasts.episodes(show), this::render);
        main.postDelayed(tick, REFRESH_MS);
    }

    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(swipe, Swipe.RIGHT);
    }

    private View backButton() {
        TextView back = Ui.text(this, "‹  Onde", 17, Font.REGULAR, Palette.ACCENT);
        back.setPadding(0, Ui.dp(this, 14), Ui.dp(this, 16), 0);
        back.setOnClickListener(v -> finish());
        return back;
    }

    private void render(List<FeedItem> items) {
        list.removeAllViews();
        hintIfEmpty(items);
        for (FeedItem item : items) {
            list.addView(card(item), Ui.matchWidth());
            list.addView(Ui.gap(this, 10));
        }
    }

    private void hintIfEmpty(List<FeedItem> items) {
        if (items.isEmpty()) {
            list.addView(Ui.text(this, "Aucun épisode : actualisez dans Onde.", 17, Font.REGULAR, Palette.SECONDARY));
        }
    }

    private View card(final FeedItem item) {
        final File file = Podcasts.episodeFile(show, item);
        EpisodeState state = EpisodeState.of(file.exists(), DownloadService.isPending(file));
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        int pad = Ui.dp(this, 16);
        card.setPadding(pad, pad, pad, pad);
        card.addView(Ui.text(this, item.title, 16, Font.MEDIUM, Palette.LABEL));
        card.addView(Ui.gap(this, 6));
        card.addView(Ui.text(this, details(item) + listened(file), 13, Font.REGULAR, Palette.SECONDARY));
        card.addView(Ui.gap(this, 10));
        card.addView(Ui.text(this, state.action, 15, Font.MEDIUM, actionColour(state)));
        card.setOnClickListener(v -> open(item, file));
        card.setOnLongClickListener(v -> confirmDelete(file));
        return card;
    }

    private String listened(File file) {
        return Listened.mark(positions.finishedAt(Episode.key(file.getParentFile().getName(), file.getName())));
    }

    private static int actionColour(EpisodeState state) {
        return state == EpisodeState.DOWNLOADING ? Palette.SECONDARY : Palette.ACCENT;
    }

    private static String details(FeedItem item) {
        String date = new SimpleDateFormat("d MMM yyyy", Locale.FRENCH).format(new Date(item.published));
        return date + "  ·  " + Durations.human(item.durationMs / 1000);
    }

    private void open(FeedItem item, File file) {
        if (file.exists()) {
            startActivity(new Intent(this, PlayerActivity.class).putExtra(PlayerActivity.EXTRA_PATH, file.getPath()));
        } else {
            download(item, file);
        }
    }

    private void download(FeedItem item, File file) {
        try {
            DownloadService.start(this, item.url, file);
            tick();
        } catch (IOException e) {
            Toast.makeText(this, "Impossible d'écrire sur la carte SD", Toast.LENGTH_LONG).show();
        }
    }

    private boolean confirmDelete(final File file) {
        if (!file.exists()) return false;
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Supprimer cet épisode du téléphone ?")
                .setPositiveButton("Supprimer", (d, w) -> file.delete())
                .setNegativeButton("Annuler", null)
                .show();
        return true;
    }

    private View unsubscribeButton() {
        TextView button = Ui.text(this, "Se désabonner", 15, Font.MEDIUM, Palette.SECONDARY);
        int pad = Ui.dp(this, 12);
        button.setPadding(pad, pad, pad, pad);
        button.setBackground(Ui.pressable(this));
        button.setOnClickListener(v -> new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Se désabonner de « " + show.title + " » ?")
                .setMessage("Les épisodes déjà téléchargés restent sur le téléphone.")
                .setPositiveButton("Se désabonner", this::unsubscribe)
                .setNegativeButton("Annuler", null)
                .show());
        return button;
    }

    private void unsubscribe(DialogInterface dialog, int which) {
        Podcasts.unsubscribe(show);
        finish();
    }
}
