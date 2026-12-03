package ch.dumbphone.player;

import android.os.Bundle;
import android.widget.LinearLayout;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.music.MusicLibrary;
import ch.dumbphone.core.music.Track;
import ch.dumbphone.core.music.TrackGroup;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import java.util.List;

/**
 * Music below the tab: all albums or all artists ({@link #EXTRA_ALBUM} only), or the songs of one of
 * them ({@link #EXTRA_GROUP} too). A swipe to the right goes back.
 */
public class MusicActivity extends ThemedActivity {
    static final String EXTRA_ALBUM = "album";
    static final String EXTRA_GROUP = "group";

    private LinearLayout page;
    private boolean albums;
    /** Null for the list of all albums or artists. */
    private String group;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        albums = getIntent().getBooleanExtra(EXTRA_ALBUM, true);
        group = getIntent().getStringExtra(EXTRA_GROUP);
        exitWith(Slides.FROM_LEFT, Slides.TO_RIGHT);
        page = Ui.scrollingPage(this);
        page.addView(Ui.text(this, "‹  Onde", 17, Font.REGULAR, Palette.ACCENT));
        page.getChildAt(0).setOnClickListener(v -> finish());
        page.getChildAt(0).setPadding(0, Ui.dp(this, 14), 0, 0);
        page.addView(Ui.largeTitle(this, title()));
        Async.load(() -> groups(MusicStore.tracks(this)), this::render);
    }

    private String title() {
        return group != null ? group : kind();
    }

    private String kind() {
        return albums ? "Albums" : "Artistes";
    }

    private List<TrackGroup> groups(List<Track> tracks) {
        return albums ? MusicLibrary.albums(tracks) : MusicLibrary.artists(tracks);
    }

    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(swipe, Swipe.RIGHT);
    }

    private void render(List<TrackGroup> all) {
        if (group == null) listGroups(all); else listSongs(MusicLibrary.tracksOf(all, group));
    }

    private void listGroups(List<TrackGroup> all) {
        for (TrackGroup g : all) {
            page.addView(MusicViews.groupCard(this, g, albums), Ui.matchWidth());
            page.addView(Ui.gap(this, 10));
        }
    }

    private static String artistOf(List<Track> tracks) {
        return tracks.isEmpty() ? "" : tracks.get(0).artist;
    }

    private void listSongs(final List<Track> tracks) {
        String artist = artistOf(tracks);
        page.addView(MusicViews.playButtons(this, v -> MusicViews.play(this, group, artist, tracks, 0, false),
                v -> MusicViews.play(this, group, artist, tracks, 0, true)), Ui.matchWidth());
        page.addView(Ui.gap(this, 12));
        for (int i = 0; i < tracks.size(); i++) {
            final int index = i;
            page.addView(MusicViews.songRow(this, tracks.get(i),
                    v -> MusicViews.play(this, group, artist, tracks, index, false)), Ui.matchWidth());
        }
    }
}
