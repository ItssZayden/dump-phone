package ch.dumbphone.player;

import android.app.Activity;
import android.content.Intent;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.Durations;
import ch.dumbphone.core.music.Track;
import ch.dumbphone.core.music.TrackGroup;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Ui;
import java.util.List;
import java.util.Random;

/** The pieces the music screens share: a song row, a group card, and starting a queue. */
final class MusicViews {
    private MusicViews() {}

    /** Plays {@code tracks} from {@code index}; shuffled from a random song when {@code shuffle}. */
    static void play(Activity activity, String name, String artist, List<Track> tracks, int index, boolean shuffle) {
        String[] paths = each(tracks, t -> t.path);
        activity.startActivity(new Intent(activity, PlayerActivity.class)
                .putExtra(PlayerActivity.EXTRA_SONGS, paths)
                .putExtra(PlayerActivity.EXTRA_TITLES, each(tracks, t -> t.title))
                .putExtra(PlayerActivity.EXTRA_INDEX, shuffle ? new Random().nextInt(paths.length) : index)
                .putExtra(PlayerActivity.EXTRA_SHUFFLE, shuffle)
                .putExtra(PlayerActivity.EXTRA_NAME, name)
                .putExtra(PlayerActivity.EXTRA_ARTIST, artist));
    }

    /** Reads one text field of a track. */
    private interface Field {
        String of(Track track);
    }

    private static String[] each(List<Track> tracks, Field field) {
        String[] values = new String[tracks.size()];
        for (int i = 0; i < values.length; i++) values[i] = field.of(tracks.get(i));
        return values;
    }


    /** Title over artist, duration at the right; a tap plays from this song. */
    static View songRow(Activity activity, Track track, View.OnClickListener play) {
        LinearLayout row = new LinearLayout(activity);
        row.setBackground(Ui.pressable(activity));
        int pad = Ui.dp(activity, 10);
        row.setPadding(Ui.dp(activity, 4), pad, Ui.dp(activity, 4), pad);
        LinearLayout text = Ui.column(activity);
        TextView title = Ui.text(activity, track.title, 16, Font.MEDIUM, Palette.LABEL);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        text.addView(title);
        text.addView(Ui.gap(activity, 3));
        text.addView(Ui.text(activity, track.artist, 13, Font.REGULAR, Palette.SECONDARY));
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(Ui.text(activity, Durations.clock(track.durationMs), 13, Font.MEDIUM, Palette.SECONDARY));
        row.setOnClickListener(play);
        return row;
    }

    /** An album or artist card; a tap opens its songs. */
    static View groupCard(final Activity activity, final TrackGroup group, final boolean album) {
        LinearLayout card = Ui.column(activity);
        card.setBackground(Ui.card(activity));
        int pad = Ui.dp(activity, 16);
        card.setPadding(pad, pad, pad, pad);
        card.addView(Ui.text(activity, group.name, 17, Font.MEDIUM, Palette.LABEL));
        card.addView(Ui.gap(activity, 4));
        card.addView(Ui.text(activity, group.detail, 13, Font.REGULAR, Palette.SECONDARY));
        card.setOnClickListener(v -> activity.startActivity(new Intent(activity, MusicActivity.class)
                .putExtra(MusicActivity.EXTRA_GROUP, group.name).putExtra(MusicActivity.EXTRA_ALBUM, album)));
        return card;
    }

    /** "Lecture" and "Aléatoire" side by side. */
    static View playButtons(Activity activity, View.OnClickListener inOrder, View.OnClickListener shuffled) {
        LinearLayout row = new LinearLayout(activity);
        row.addView(button(activity, "Lecture", inOrder), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(new View(activity), new LinearLayout.LayoutParams(Ui.dp(activity, 10), 1));
        row.addView(button(activity, "Aléatoire", shuffled), new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    static TextView button(Activity activity, String label, View.OnClickListener action) {
        TextView button = Ui.text(activity, label, 15, Font.MEDIUM, Palette.ACCENT);
        button.setGravity(android.view.Gravity.CENTER);
        int pad = Ui.dp(activity, 14);
        button.setPadding(pad, pad, pad, pad);
        button.setBackground(Ui.card(activity));
        button.setOnClickListener(action);
        return button;
    }
}
