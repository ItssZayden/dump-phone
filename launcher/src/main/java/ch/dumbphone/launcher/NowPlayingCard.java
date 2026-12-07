package ch.dumbphone.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.NowPlaying;
import ch.dumbphone.core.theme.Tint;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.RoundButton;
import ch.dumbphone.ui.Ui;

/**
 * The home screen's player: what Onde plays (song, book or episode), with previous, play/pause and next.
 * Hidden when nothing is loaded. A tap on the text opens Onde's player.
 */
final class NowPlayingCard extends LinearLayout {
    private final Activity activity;
    private final TextView title;
    private final TextView subtitle;
    private final RoundButton playPause;
    /** True while the receiver is registered. */
    private boolean listening;
    private final BroadcastReceiver states = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent state) {
            show(state);
        }
    };

    NowPlayingCard(Activity activity) {
        super(activity);
        this.activity = activity;
        setGravity(Gravity.CENTER_VERTICAL);
        setBackground(Ui.inverseCard(activity));
        setPadding(Ui.dp(activity, 12), Ui.dp(activity, 10), Ui.dp(activity, 8), Ui.dp(activity, 10));
        View cover = new View(activity);
        cover.setBackground(Ui.rounded(Tint.mix(Palette.LABEL, Palette.ACCENT, 0.45), Ui.dp(activity, 10)));
        LayoutParams square = new LayoutParams(Ui.dp(activity, 44), Ui.dp(activity, 44));
        square.rightMargin = Ui.dp(activity, 10);
        addView(cover, square);
        LinearLayout text = Ui.column(activity);
        title = line(13, Font.MEDIUM, Palette.BACKGROUND);
        subtitle = line(11, Font.REGULAR, Palette.INVERSE_SECONDARY);
        text.addView(title);
        text.addView(Ui.gap(activity, 2));
        text.addView(subtitle);
        text.setOnClickListener(v -> openPlayer());
        addView(text, new LayoutParams(0, -2, 1f));
        RoundButton previous = RoundButton.skip(activity, 40, 0, Palette.BACKGROUND);
        previous.showPrevious();
        addView(button(previous, NowPlaying.ACTION_PREVIOUS));
        playPause = RoundButton.playPause(activity, 44, Palette.ACCENT, Palette.ON_ACCENT);
        addView(button(playPause, NowPlaying.ACTION_TOGGLE));
        RoundButton next = RoundButton.skip(activity, 40, 0, Palette.BACKGROUND);
        next.showNext();
        addView(button(next, NowPlaying.ACTION_NEXT));
        setVisibility(GONE);
    }

    private TextView line(float sp, Font font, int color) {
        TextView line = Ui.text(activity, "", sp, font, color);
        line.setSingleLine(true);
        line.setEllipsize(TextUtils.TruncateAt.END);
        return line;
    }

    private View button(RoundButton button, String action) {
        button.setOnClickListener(v -> send(action));
        LayoutParams margin = new LayoutParams(-2, -2);
        margin.leftMargin = Ui.dp(activity, 2);
        button.setLayoutParams(margin);
        return button;
    }

    /** Starts listening, and asks Onde what it plays. */
    void attach() {
        detach();
        activity.registerReceiver(states, new IntentFilter(NowPlaying.ACTION_STATE), NowPlaying.PERMISSION, null);
        listening = true;
        send(NowPlaying.ACTION_REPORT);
    }

    /** Android 4.4 sometimes pauses an activity twice in a row, so this may come without an attach. */
    void detach() {
        if (!listening) return;
        activity.unregisterReceiver(states);
        listening = false;
    }

    private void show(Intent state) {
        boolean loaded = state.getBooleanExtra(NowPlaying.EXTRA_LOADED, false);
        setVisibility(loaded ? VISIBLE : GONE);
        title.setText(state.getStringExtra(NowPlaying.EXTRA_TITLE));
        subtitle.setText(state.getStringExtra(NowPlaying.EXTRA_SUBTITLE));
        playPause.setPlaying(state.getBooleanExtra(NowPlaying.EXTRA_PLAYING, false));
    }

    /** Onde may be missing, or not yet allowed: then the card just stays hidden. */
    private void send(String action) {
        try {
            activity.startService(new Intent(action)
                    .setComponent(new ComponentName(NowPlaying.PLAYER_PACKAGE, NowPlaying.PLAYER_SERVICE)));
        } catch (SecurityException notAllowed) {
            setVisibility(GONE);
        }
    }

    private void openPlayer() {
        activity.startActivity(new Intent().setComponent(
                new ComponentName(NowPlaying.PLAYER_PACKAGE, NowPlaying.PLAYER_PACKAGE + ".PlayerActivity")));
    }
}
