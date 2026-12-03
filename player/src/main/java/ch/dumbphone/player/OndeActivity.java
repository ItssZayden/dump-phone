package ch.dumbphone.player;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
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
import ch.dumbphone.journal.JournalPage;
import ch.dumbphone.sumiflow.LibraryPage;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.ProgressLine;
import ch.dumbphone.ui.Slides;
import ch.dumbphone.ui.Tabs;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;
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
 * Onde, right of home: "Lecture" holds SumiFlow's shelves (books, manga) and the reading journal;
 * "Écoute" holds the audiobooks, the podcasts (which Onde follows, refreshes and downloads) and music.
 */
public class OndeActivity extends ThemedActivity {
    private static final int READING = 0;
    private static final int BOOKS = 0;

    /** Everything the Écoute tab lists, with the path each item opens from. */
    private static final class Shelves {
        final Map<Audiobook, String> books = new LinkedHashMap<>();
        final Map<Audiobook, String> episodes = new LinkedHashMap<>();
        final Map<Audiobook, Long> downloaded = new LinkedHashMap<>();
        List<Subscription> shows = Collections.emptyList();
        List<Track> songs = Collections.emptyList();
    }

    /** What each Écoute tab shows: Livres, Podcasts, Musique. */
    private final List<Runnable> sections = new ArrayList<>();
    /** What each Lecture tab shows: Livres, Manga, Journal. */
    private final List<Runnable> readingSections = new ArrayList<>();
    private Tabs reading;
    private Positions positions;
    private Tabs mode;
    private Tabs listening;
    /** Everything under the tabs; rebuilt on every render. */
    private LinearLayout content;
    /** Null until the first load of the Écoute tab finishes. */
    private Shelves shelves;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        positions = new Positions(this);
        NightlyRefresh.schedule(this);
        sections.add(this::showBooks);
        sections.add(this::showPodcasts);
        sections.add(this::showMusic);
        readingSections.add(() -> new LibraryPage(this, content).showBooks());
        readingSections.add(() -> new LibraryPage(this, content).showManga());
        readingSections.add(() -> new JournalPage(this, content).show());
        exitWith(Slides.FROM_RIGHT, Slides.TO_LEFT);
        LinearLayout page = Ui.scrollingPage(this);
        page.addView(Ui.largeTitle(this, "Onde"));
        mode = Tabs.of(this, this::render, "Lecture", "Écoute");
        page.addView(mode, Ui.matchWidth());
        page.addView(Ui.gap(this, 10));
        reading = Tabs.of(this, this::showReading, "Livres", "Manga", "Journal");
        page.addView(reading, Ui.matchWidth());
        listening = Tabs.of(this, this::showListening, "Livres", "Podcasts", "Musique");
        page.addView(listening, Ui.matchWidth());
        page.addView(Ui.gap(this, 18));
        content = Ui.column(this);
        page.addView(content, Ui.matchWidth());
    }

    @Override protected void onShow() {
        render();
    }

    /** Onde sits right of home: a swipe to the left goes back. */
    @Override protected boolean onSwipe(Swipe swipe) {
        return closeOn(swipe, Swipe.LEFT);
    }

    private void render() {
        content.removeAllViews();
        if (mode.selected() == READING) renderReading(); else renderListening();
    }

    private void renderReading() {
        listening.setVisibility(View.GONE);
        reading.setVisibility(View.VISIBLE);
        showReading();
    }

    private void renderListening() {
        reading.setVisibility(View.GONE);
        listening.setVisibility(View.VISIBLE);
        Async.load(() -> loadShelves(Metadata.quick(this)), this::quickLoaded);
    }

    private void showReading() {
        showSection(readingSections, reading);
    }

    /** Clears the content and shows what the selected sub-tab holds. */
    private void showSection(List<Runnable> shown, Tabs tabs) {
        content.removeAllViews();
        shown.get(tabs.selected()).run();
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

    /** Ignored when the user went back to Lecture while Écoute was loading. */
    private void shelvesLoaded(Shelves loaded) {
        shelves = loaded;
        if (mode.selected() != READING) showListening();
    }

    private void showListening() {
        showSection(sections, listening);
    }

    private void showBooks() {
        renderShelf(shelves.books, "Bibliothèque", "Copiez des livres audio dans Music/Livres audio, un dossier par livre.");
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
        content.addView(Ui.gap(this, 10));
        content.addView(autoDeleteButton(), Ui.matchWidth());
        content.addView(Ui.gap(this, 18));
        renderShelf(shelves.episodes, "Épisodes téléchargés", "Aucun épisode téléchargé pour l'instant.");
        content.addView(Ui.gap(this, 6));
        content.addView(Ui.caption(this, "Émissions"));
        content.addView(Ui.gap(this, 8));
        for (Subscription show : shelves.shows) {
            content.addView(showCard(show), Ui.matchWidth());
            content.addView(Ui.gap(this, 10));
        }
    }

    private View podcastActions() {
        LinearLayout row = new LinearLayout(this);
        row.addView(actionButton("+  Ajouter", v -> askFeedAddress()), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(Ui.gap(this, 0), new LinearLayout.LayoutParams(Ui.dp(this, 10), 1));
        row.addView(actionButton("Actualiser", v -> refreshAll()), new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private View autoDeleteButton() {
        String state = positions.autoDelete() ? "oui" : "non";
        return actionButton("Écoutés effacés après 7 jours : " + state, v -> toggleAutoDelete());
    }

    private void toggleAutoDelete() {
        positions.setAutoDelete(!positions.autoDelete());
        showListening();
    }

    private TextView actionButton(String label, View.OnClickListener action) {
        TextView button = Ui.text(this, label, 15, Font.MEDIUM, Palette.ACCENT);
        button.setGravity(android.view.Gravity.CENTER);
        int pad = Ui.dp(this, 14);
        button.setPadding(pad, pad, pad, pad);
        button.setBackground(Ui.card(this));
        button.setOnClickListener(action);
        return button;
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
        Async.load(() -> Podcasts.refreshAll(this), failures -> done(failures, "Podcasts à jour"));
    }

    private void done(int failures, String success) {
        toast(failures == 0 ? success : failures + " flux n'ont pas pu être lus");
        render();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private View showCard(final Subscription show) {
        TextView card = Ui.text(this, show.title, 17, Font.MEDIUM, Palette.LABEL);
        int pad = Ui.dp(this, 18);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(Ui.card(this));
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
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        int pad = Ui.dp(this, 18);
        card.setPadding(pad, pad, pad, pad);
        card.addView(Ui.text(this, book.author.toUpperCase(Locale.FRENCH), 12, Font.MEDIUM, Palette.ACCENT));
        card.addView(Ui.gap(this, 6));
        card.addView(Ui.text(this, book.name, 20, Font.BOLD, Palette.LABEL));
        card.addView(Ui.gap(this, 16));
        ProgressLine line = new ProgressLine(this);
        line.setProgress(book.progress(at));
        card.addView(line, Ui.matchWidth());
        card.addView(Ui.gap(this, 8));
        card.addView(footer(book, at), Ui.matchWidth());
        card.setOnClickListener(v -> startActivity(new Intent(this, PlayerActivity.class)
                .putExtra(PlayerActivity.EXTRA_PATH, path)));
        return card;
    }

    private View footer(Audiobook book, Position at) {
        LinearLayout footer = new LinearLayout(this);
        footer.addView(Ui.text(this, footerLeft(book), 13, Font.MEDIUM, Palette.SECONDARY),
                new LinearLayout.LayoutParams(0, -2, 1f));
        footer.addView(Ui.text(this, Durations.human(book.remainingMs(at) / 1000) + " restantes", 13,
                Font.MEDIUM, Palette.SECONDARY));
        return footer;
    }

    /** Books show their chapter count; episodes show their download date, and whether they were heard. */
    private String footerLeft(Audiobook book) {
        Long downloaded = shelves.downloaded.get(book);
        if (downloaded == null) return book.chapters().size() + " chapitres";
        return new SimpleDateFormat("d MMM", Locale.FRENCH).format(new Date(downloaded))
                + Listened.mark(positions.finishedAt(book.title));
    }
}
