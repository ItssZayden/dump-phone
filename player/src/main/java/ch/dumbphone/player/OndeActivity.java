package ch.dumbphone.player;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import ch.dumbphone.core.Durations;
import ch.dumbphone.core.launcher.Swipe;
import ch.dumbphone.core.music.MusicLibrary;
import ch.dumbphone.core.music.Track;
import ch.dumbphone.core.player.Audiobook;
import ch.dumbphone.core.player.Bookshelf;
import ch.dumbphone.core.player.Episode;
import ch.dumbphone.core.player.Listened;
import ch.dumbphone.core.player.Position;
import ch.dumbphone.core.podcast.Subscription;
import ch.dumbphone.sumiflow.LibraryPage;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.BottomNav;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ShelfCard;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
import ch.dumbphone.ui.WrapLayout;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Onde, right of home, with a bar of five parts at the bottom: SumiFlow's shelves (books, manga), then the
 * audiobooks, the podcasts (which Onde follows, refreshes and downloads) and music.
 */
public class OndeActivity extends ThemedActivity {
    private static final String[] PARTS = {"Livres", "Manga", "Audio", "Podcasts", "Musique"};
    private static final String[] TITLES = {"Livres", "Manga", "Livres audio", "Podcasts", "Musique"};
    /** The first part that lists the audio files, which are read off the main thread. */
    private static final int LISTENING = 2;
    /** The part shown, kept while Onde lives. */
    private static int part;

    /** Everything the Écoute tab lists, with the path each item opens from. */
    private static final class Shelves {
        final Map<Audiobook, String> books = new LinkedHashMap<>();
        final Map<Audiobook, String> episodes = new LinkedHashMap<>();
        final Map<Audiobook, Long> downloaded = new LinkedHashMap<>();
        List<Subscription> shows = Collections.emptyList();
        List<Track> songs = Collections.emptyList();
    }

    /** What each part shows. The reading journal is in the statistics, from home. */
    private final List<Runnable> sections = new ArrayList<>();
    private Positions positions;
    private BottomNav nav;
    private TextView title;
    /** Everything under the tabs; rebuilt on every render. */
    private LinearLayout content;
    /** Null until the first load of the Écoute tab finishes. */
    private Shelves shelves;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        positions = new Positions(this);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        NightlyRefresh.schedule(this);
        sections.add(() -> new LibraryPage(this, content).showBooks());
        sections.add(() -> new LibraryPage(this, content).showManga());
        sections.add(this::showBooks);
        sections.add(this::showPodcasts);
        sections.add(this::showMusic);
        exitWith(Slides.FROM_RIGHT, Slides.TO_LEFT);
        LinearLayout page = Ui.column(this);
        int side = Ui.dp(this, 20);
        page.setPadding(side, Ui.dp(this, 8), side, Ui.dp(this, 24));
        title = Ui.largeTitle(this, "");
        page.addView(title);
        content = Ui.column(this);
        page.addView(content, Ui.matchWidth());
        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        nav = BottomNav.of(this, this::changePart, PARTS);
        nav.select(part);
        LinearLayout root = Ui.column(this);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        View line = new View(this);
        line.setBackgroundColor(Palette.TERTIARY);
        root.addView(line, new LinearLayout.LayoutParams(-1, 1));
        root.addView(nav, Ui.matchWidth());
        setContentView(root);
    }

    private void changePart() {
        part = nav.selected();
        render();
    }

    @Override protected void onShow() {
        render();
    }

    /** Onde sits right of home: a swipe to the left goes back. */
    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(swipe, Swipe.LEFT);
    }

    /** The reading parts show at once; the listening ones once their files are read. */
    private void render() {
        title.setText(TITLES[part]);
        content.removeAllViews();
        if (part < LISTENING) showPart(); else Async.load(() -> loadShelves(Metadata.quick(this)), this::quickLoaded);
    }

    /** Clears the content and shows what the chosen part holds. */
    private void showPart() {
        content.removeAllViews();
        sections.get(part).run();
    }

    /** First what the cache knows, shown at once; then the files read again, which can take a while. */
    private void quickLoaded(Shelves quick) {
        shelvesLoaded(quick);
        Async.load(() -> loadShelves(Metadata.full(this)), this::shelvesLoaded);
    }

    private Shelves loadShelves(Metadata meta) {
        Shelves loaded = new Shelves();
        for (File folder : Library.bookFolders()) loaded.books.put(Library.book(meta, folder), folder.getPath());
        Podcasts.deleteOldListened(positions, Library.episodes(meta));
        addEpisodes(loaded, meta);
        loaded.shows = Podcasts.subscriptions();
        loaded.songs = MusicLibrary.songs(MusicStore.tracks(this));
        return loaded;
    }

    private void addEpisodes(Shelves loaded, Metadata meta) {
        for (Episode episode : Library.episodes(meta)) {
            Audiobook book = episode.asAudiobook();
            loaded.episodes.put(book, episode.path);
            loaded.downloaded.put(book, episode.modified);
        }
    }

    /** Ignored when the user went to a reading part while the files were read. */
    private void shelvesLoaded(Shelves loaded) {
        shelves = loaded;
        if (part >= LISTENING) showPart();
    }

    private void showBooks() {
        if (shelves.books.isEmpty()) content.addView(Ui.text(this, "Copiez des livres audio dans Music/Livres audio, un "
                + "dossier par livre ; un dossier de livres fait une collection.", 17, Font.REGULAR, Palette.SECONDARY));
        else new AudioShelf(this, positions, shelves.books).show(content);
    }

    /** Albums and artists open their own screens; below, every song A to Z. */
    private void showMusic() {
        LinearLayout row = new LinearLayout(this);
        row.addView(MusicViews.button(this, "Albums", v -> openMusic(true)), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(new View(this), new LinearLayout.LayoutParams(Ui.dp(this, 10), 1));
        row.addView(MusicViews.button(this, "Artistes", v -> openMusic(false)), new LinearLayout.LayoutParams(0, -2, 1f));
        content.addView(row, Ui.matchWidth());
        content.addView(Ui.gap(this, 10));
        listSongs(shelves.songs);
    }

    private void listSongs(final List<Track> songs) {
        if (songs.isEmpty()) {
            content.addView(Ui.text(this, "Copiez des MP3 dans le dossier Music du téléphone.", 17, Font.REGULAR,
                    Palette.SECONDARY));
        } else {
            listAllSongs(songs);
        }
    }

    private void listAllSongs(final List<Track> songs) {
        content.addView(MusicViews.button(this, "Tout en aléatoire", v -> MusicViews.play(this, "Titres", "", songs, 0, true)),
                Ui.matchWidth());
        content.addView(Ui.gap(this, 18));
        content.addView(Ui.caption(this, songs.size() + " titres"));
        for (int i = 0; i < songs.size(); i++) addSong(songs, i);
    }

    private void addSong(List<Track> songs, int index) {
        content.addView(MusicViews.songRow(this, songs.get(index),
                v -> MusicViews.play(this, "Titres", "", songs, index, false)), Ui.matchWidth());
    }

    private void openMusic(boolean albums) {
        startActivity(new Intent(this, MusicActivity.class).putExtra(MusicActivity.EXTRA_ALBUM, albums));
    }

    private void showPodcasts() {
        content.addView(podcastActions(), Ui.matchWidth());
        content.addView(Ui.gap(this, 16));
        renderShelf(shelves.episodes, "Épisodes téléchargés", "Aucun épisode téléchargé pour l'instant.");
        content.addView(Ui.gap(this, 6));
        content.addView(Ui.caption(this, "Émissions"));
        content.addView(Ui.gap(this, 8));
        for (Subscription show : shelves.shows) content.addView(showCard(show), Ui.matchWidth());
    }

    /** Add, refresh, and the two settings, as chips. */
    private View podcastActions() {
        WrapLayout chips = new WrapLayout(this, 8);
        chips.addView(actionButton("+ Ajouter", v -> askFeedAddress()));
        chips.addView(actionButton("Actualiser", v -> refreshAll()));
        chips.addView(autoDownloadButton());
        chips.addView(autoDeleteButton());
        return chips;
    }

    private View autoDownloadButton() {
        String state = positions.autoDownload() ? "oui" : "non";
        return actionButton("Nouveaux épisodes la nuit (wifi) : " + state, v -> toggleAutoDownload());
    }

    private void toggleAutoDownload() {
        positions.setAutoDownload(!positions.autoDownload());
        showPart();
    }

    private View autoDeleteButton() {
        return actionButton(Listened.keepLabel(positions.keepDays()), v -> chooseKeepDays());
    }

    private void chooseKeepDays() {
        new AlertDialog.Builder(this, Palette.dialogTheme())
                .setTitle("Effacer les épisodes écoutés")
                .setItems(Listened.keepChoices(), (d, which) -> keepFor(Listened.KEEP_DAYS[which]))
                .show();
    }

    private void keepFor(int days) {
        positions.setKeepDays(days);
        showPart();
    }

    private TextView actionButton(String label, View.OnClickListener action) {
        TextView chip = Ui.chip(this, label, false);
        chip.setOnClickListener(action);
        return chip;
    }

    private void askFeedAddress() {
        AlertDialog.Builder dialog = new AlertDialog.Builder(this, Palette.dialogTheme());
        final EditText field = Ui.dialogField(dialog);
        field.setHint("https://…/flux.xml");
        field.setSingleLine(true);
        dialog.setTitle("Ajouter un podcast")
                .setMessage("Collez l'adresse du flux RSS du podcast.")
                .setView(field)
                .setPositiveButton("Ajouter", (d, w) -> subscribe(field.getText().toString().trim()))
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void subscribe(String url) {
        Subscription added = new Subscription(url, url);
        Podcasts.subscribe(added);
        toast("Ajout en cours…");
        Async.load(() -> Podcasts.refreshOne(this, added), failures -> done(failures, "Podcast ajouté"));
    }

    private void refreshAll() {
        toast("Actualisation…");
        Async.load(this::refreshAndQueue, failures -> done(failures, "Podcasts à jour"));
    }

    /** As at night, the new episodes of the week follow the refresh. */
    private int refreshAndQueue() {
        int failures = Podcasts.refreshAll(this);
        Podcasts.downloadNew(this, positions);
        return failures;
    }

    private void done(int failures, String success) {
        toast(failures == 0 ? success : failures + " flux n'ont pas pu être lus");
        render();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    /** A show as a row: the first letter of its name in a tile, then the name. */
    private View showCard(final Subscription show) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));
        card.setBackground(Ui.pressable(this));
        card.addView(Ui.letterTile(this, show.title, false));
        TextView name = Ui.text(this, show.title, 15, Font.MEDIUM, Palette.LABEL);
        name.setPadding(Ui.dp(this, 14), 0, 0, 0);
        card.addView(name);
        card.setOnClickListener(v -> startActivity(new Intent(this, ShowActivity.class)
                .putExtra(ShowActivity.EXTRA_URL, show.url).putExtra(ShowActivity.EXTRA_TITLE, show.title)));
        return card;
    }

    private void renderShelf(Map<Audiobook, String> items, String caption, String emptyHint) {
        if (items.isEmpty()) {
            content.addView(Ui.text(this, emptyHint, 17, Font.REGULAR, Palette.SECONDARY));
            return;
        }
        listShelf(items, caption);
    }

    private void listShelf(Map<Audiobook, String> items, String caption) {
        Bookshelf shelf = Bookshelf.of(new ArrayList<>(items.keySet()), positions.last());
        if (shelf.current != null) section("En cours", Collections.singletonList(shelf.current), items);
        section(caption, shelf.others, items);
    }

    private void section(String caption, List<Audiobook> books, Map<Audiobook, String> paths) {
        content.addView(Ui.caption(this, caption));
        content.addView(Ui.gap(this, 8));
        for (Audiobook book : books) {
            content.addView(card(book, paths.get(book)), Ui.matchWidth());
            content.addView(Ui.gap(this, 10));
        }
        content.addView(Ui.gap(this, 12));
    }

    private View card(final Audiobook book, final String path) {
        Position at = positions.of(book);
        return ShelfCard.make(this, book.author, book.name, book.progress(at), footerLeft(book),
                Durations.human(book.remainingMs(at) / 1000) + " restantes",
                v -> startActivity(new Intent(this, PlayerActivity.class).putExtra(PlayerActivity.EXTRA_PATH, path)));
    }

    /** Books show their chapter count; episodes show their download date, and whether they were heard. */
    private String footerLeft(Audiobook book) {
        Long downloaded = shelves.downloaded.get(book);
        if (downloaded == null) return book.chapters().size() + " chapitres";
        return new SimpleDateFormat("d MMM", Locale.FRENCH).format(new Date(downloaded))
                + Listened.mark(positions.finishedAt(book.title));
    }
}
