package ch.dumbphone.sumiflow;

import android.app.AlertDialog;
import android.content.Context;
import ch.dumbphone.core.menu.ConfigMenu;
import ch.dumbphone.core.menu.MenuActivation;
import ch.dumbphone.core.menu.MenuItem;
import ch.dumbphone.core.menu.TouchMenu;
import ch.dumbphone.core.reader.Comfort;
import ch.dumbphone.core.reader.ReaderFont;
import ch.dumbphone.core.reader.ReaderSettings;
import ch.dumbphone.core.reader.StatusBar;
import ch.dumbphone.ui.Palette;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * What KOReader's top menu holds for a book, in KOReader's order (frontend/ui/elements/reader_menu_order.lua) and
 * with its French names; the entries SumiFlow cannot do are left out, as KOReader leaves out those of a missing
 * plugin. Tabs: navigation, typesetting, settings, tools, search, file browser, main menu.
 */
final class BookMenu {
    /** What the menu asks of the book's screen. */
    interface Reader {
        void showContents();

        void showBookmarks();

        void goToPage();

        void skim();

        boolean canGoBack();

        void back();

        boolean canGoForward();

        void forward();

        ReaderSettings settings();

        void apply(ReaderSettings settings);

        Comfort comfortNow();

        void comfort(Comfort comfort);

        int statusMode();

        void statusMode(int mode);

        MenuActivation menuActivation();

        void menuActivation(MenuActivation chosen);

        boolean scrolling();

        void scrolling(boolean on);

        /** Time left on the timer, as "0:12:00"; empty when it is off. */
        String timerLeft();

        void timer(int minutes);

        void lookUpTyped();

        void wikipediaTyped();

        void search();

        boolean hasLastSearch();

        void lastSearch();

        void bookInfo();

        void bookStats();

        void close();
    }

    private final Context context;
    private final Reader reader;

    BookMenu(Context context, Reader reader) {
        this.context = context;
        this.reader = reader;
    }

    List<TouchMenu.Tab> tabs() {
        return Arrays.asList(
                TouchMenu.Tab.of("appbar.navigation", this::navigation),
                TouchMenu.Tab.of("appbar.typeset", this::typeset),
                TouchMenu.Tab.of("appbar.settings", this::settings),
                TouchMenu.Tab.of("appbar.tools", this::tools),
                TouchMenu.Tab.of("appbar.search", this::search),
                TouchMenu.Tab.action("appbar.filebrowser", reader::close),
                TouchMenu.Tab.of("appbar.menu", this::main));
    }

    /**
     * KOReader's bottom menu (frontend/ui/data/creoptions.lua), with its French names: rotation, margins, view, text
     * size, contrast. Its other options (two columns, render mode, word spacing, contrast, hinting...) SumiFlow cannot do.
     */
    List<ConfigMenu.Tab> bottom() {
        ReaderSettings d = ReaderSettings.DEFAULT;
        return Arrays.asList(
                ConfigMenu.Tab.of("appbar.rotation", ConfigMenu.Option.toggle("Pivoter",
                        new String[] {"Portrait", "Paysage"}, 0, () -> reader.comfortNow().landscape ? 1 : 0,
                        at -> reader.comfort(reader.comfortNow().withLandscape(at == 1)))),
                ConfigMenu.Tab.of("appbar.crop",
                        ConfigMenu.Option.progress("Marges G/D", ReaderSettings.marginLabels(), d.margin,
                                () -> reader.settings().margin, at -> reader.apply(reader.settings().withMargin(at))),
                        ConfigMenu.Option.progress("Marge du haut", ReaderSettings.verticalLabels(), d.vertical,
                                () -> reader.settings().vertical, at -> reader.apply(reader.settings().withTop(at))),
                        ConfigMenu.Option.progress("Marge du bas", ReaderSettings.verticalLabels(), d.bottom,
                                () -> reader.settings().bottom, at -> reader.apply(reader.settings().withBottom(at)))),
                ConfigMenu.Tab.of("appbar.pageview",
                        ConfigMenu.Option.toggle("Mode d’affichage", new String[] {"Page", "Continu"}, 0,
                                () -> reader.scrolling() ? 1 : 0, at -> reader.scrolling(at == 1)),
                        ConfigMenu.Option.progress("Interligne", ReaderSettings.spacingLabels(), d.spacing,
                                () -> reader.settings().spacing, at -> reader.apply(reader.settings().withSpacing(at)))),
                ConfigMenu.Tab.of("appbar.textsize",
                        ConfigMenu.Option.progress("Taille de la police", ReaderSettings.sizeLabels(), d.size,
                                () -> reader.settings().size,
                                at -> reader.apply(reader.settings().withSize(at - reader.settings().size))),
                        ConfigMenu.Option.toggle("Espacement des mots", ReaderSettings.wordLabels(), d.words,
                                () -> reader.settings().words, at -> reader.apply(reader.settings().withWords(at)))),
                ConfigMenu.Tab.of("appbar.contrast",
                        ConfigMenu.Option.progress("Contraste", ReaderSettings.contrastLabels(), d.contrast,
                                () -> reader.settings().contrast, at -> reader.apply(reader.settings().withContrast(at))),
                        ConfigMenu.Option.toggle("Épaisseur de la police", ReaderSettings.weightLabels(), d.weight,
                                () -> reader.settings().weight, at -> reader.apply(reader.settings().withWeight(at)))));
    }

    private List<MenuItem> navigation() {
        return Arrays.asList(
                MenuItem.of("Table des matières", reader::showContents),
                MenuItem.of("Signets", reader::showBookmarks).separator(),
                MenuItem.of("Aller à la page", reader::goToPage),
                MenuItem.of("Feuilleter le document", reader::skim),
                MenuItem.of(this::autoturnText, this::chooseAutoturn)
                        .checked(() -> reader.comfortNow().turn > 0).separator(),
                MenuItem.of("Retourner à l’emplacement précédent", reader::back).enabled(reader::canGoBack),
                MenuItem.of("Avancer vers l'emplacement suivant", reader::forward).enabled(reader::canGoForward));
    }

    private String autoturnText() {
        int turn = reader.comfortNow().turn;
        String name = "Changement de page automatique";
        return turn == 0 ? name : name + " (" + Comfort.turnLabels()[turn] + ")";
    }

    private void chooseAutoturn() {
        BookDialogs.choose(context, "Changement de page automatique", Comfort.turnLabels(), reader.comfortNow().turn,
                at -> reader.comfort(reader.comfortNow().withTurn(at)));
    }

    private List<MenuItem> typeset() {
        return Arrays.asList(
                MenuItem.sub("Paramètres de document", () -> Arrays.asList(
                        MenuItem.of("Rétablir les paramètres par défaut du document", this::askReset))).separator(),
                MenuItem.sub(() -> "Police : " + reader.settings().font.label, this::fonts));
    }

    private void askReset() {
        new AlertDialog.Builder(context, Palette.dialogTheme())
                .setMessage("Rétablir les valeurs par défaut des paramètres du document ?\n\n"
                        + "La position de lecture, les surlignages et les signets seront conservés.")
                .setPositiveButton("Réinitialiser", (d, w) -> reader.apply(ReaderSettings.DEFAULT))
                .setNegativeButton("Annuler", null)
                .show();
    }

    private List<MenuItem> fonts() {
        List<MenuItem> fonts = new ArrayList<>();
        for (ReaderFont font : ReaderFont.values()) {
            fonts.add(MenuItem.of(font.label, () -> reader.apply(reader.settings().withFont(font)))
                    .radio(() -> reader.settings().font == font));
        }
        return fonts;
    }

    private List<MenuItem> settings() {
        return Arrays.asList(
                MenuItem.of("Éclairage", this::chooseLight),
                MenuItem.of("Mode nuit", () -> reader.comfort(reader.comfortNow().withNight(!reader.comfortNow().night)))
                        .checked(() -> reader.comfortNow().night),
                MenuItem.of("Mode nuit automatique (21 h à 7 h)", () -> reader.comfort(reader.comfortNow()
                        .withAutoNight(!reader.comfortNow().autoNight))).checked(() -> reader.comfortNow().autoNight)
                        .separator(),
                MenuItem.sub("Écran", () -> Arrays.asList(MenuItem.sub("Pivoter", this::rotations))).separator(),
                MenuItem.sub("Touchers et gestes", () -> Arrays.asList(MenuItem.sub("Activation du menu",
                        this::activation))).separator(),
                MenuItem.sub("Barre d’état", this::statusModes));
    }

    private void chooseLight() {
        BookDialogs.choose(context, "Éclairage", Comfort.lightLabels(), reader.comfortNow().light,
                at -> reader.comfort(reader.comfortNow().withLight(at)));
    }

    private List<MenuItem> rotations() {
        return Arrays.asList(rotation("Portrait", false), rotation("Paysage", true));
    }

    private MenuItem rotation(String name, boolean landscape) {
        return MenuItem.of(name, () -> reader.comfort(reader.comfortNow().withLandscape(landscape)))
                .radio(() -> reader.comfortNow().landscape == landscape);
    }

    /** As in KOReader, the menu opens with a tap, a swipe, or both; never with neither. */
    private List<MenuItem> activation() {
        return Arrays.asList(
                MenuItem.of("Avec un toucher", () -> reader.menuActivation(reader.menuActivation().toggleTap()))
                        .checked(() -> reader.menuActivation().tap),
                MenuItem.of("Avec un balayage", () -> reader.menuActivation(reader.menuActivation().toggleSwipe()))
                        .checked(() -> reader.menuActivation().swipe));
    }

    private List<MenuItem> statusModes() {
        List<MenuItem> modes = new ArrayList<>();
        String[] labels = StatusBar.labels();
        for (int i = 0; i < labels.length; i++) {
            int mode = i;
            modes.add(MenuItem.of(labels[i], () -> reader.statusMode(mode)).radio(() -> reader.statusMode() == mode));
        }
        return modes;
    }

    private List<MenuItem> tools() {
        return Arrays.asList(MenuItem.sub(this::timerText, this::timerItems)
                .checked(() -> !reader.timerLeft().isEmpty())
                .hold(() -> reader.timer(0)));
    }

    private String timerText() {
        String left = reader.timerLeft();
        return left.isEmpty() ? "Minuteur de lecture" : "Minuteur de lecture (" + left + ")";
    }

    private List<MenuItem> timerItems() {
        return Arrays.asList(
                MenuItem.of("Régler l’alarme", () -> BookDialogs.choose(context, "Régler l’alarme",
                        Comfort.timerLabels(), -1, at -> reader.timer(Comfort.TIMERS[at]))),
                MenuItem.of("Arrêter le minuteur", () -> reader.timer(0)).enabled(() -> !reader.timerLeft().isEmpty()));
    }

    private List<MenuItem> search() {
        return Arrays.asList(
                MenuItem.of("Rechercher dans les dictionnaires", reader::lookUpTyped),
                MenuItem.of("Recherche Wikipédia", reader::wikipediaTyped).separator(),
                MenuItem.of("Recherche en texte intégral", reader::search),
                MenuItem.of("Derniers résultats de recherche en texte intégral", reader::lastSearch)
                        .enabled(reader::hasLastSearch));
    }

    private List<MenuItem> main() {
        return Arrays.asList(
                MenuItem.of("Infos sur le livre", reader::bookInfo),
                MenuItem.of("Statistiques de lecture", reader::bookStats).separator(),
                MenuItem.of("Quitter", reader::close));
    }
}
