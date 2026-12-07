package ch.dumbphone.sumiflow;

import android.content.Context;
import android.content.SharedPreferences;
import ch.dumbphone.core.menu.MenuActivation;
import ch.dumbphone.core.reader.Bookmark;
import ch.dumbphone.core.reader.Bookmarks;
import ch.dumbphone.core.reader.Comfort;
import ch.dumbphone.core.reader.Frontlight;
import ch.dumbphone.core.reader.Highlight;
import ch.dumbphone.core.reader.Highlights;
import ch.dumbphone.core.reader.MangaLook;
import ch.dumbphone.core.reader.MangaMode;
import ch.dumbphone.core.reader.PageCrop;
import ch.dumbphone.core.reader.ReaderSettings;
import ch.dumbphone.core.reader.StatusBar;
import ch.dumbphone.core.shelf.Recent;
import ch.dumbphone.ui.PrefsCopy;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** What SumiFlow remembers: layout settings, where each book or series stopped, and how far it is read. */
final class ReaderStore {
    private static final int RECENT = 12;

    private final SharedPreferences prefs;

    ReaderStore(Context context) {
        prefs = context.getSharedPreferences("sumiflow", Context.MODE_PRIVATE);
        PrefsCopy.attach(prefs, "sumiflow");
    }

    ReaderSettings settings() {
        return ReaderSettings.decode(prefs.getString("settings", null));
    }

    void save(ReaderSettings settings) {
        prefs.edit().putString("settings", settings.encode()).apply();
    }

    Comfort comfort() {
        return Comfort.decode(prefs.getString("comfort", null));
    }

    void saveComfort(Comfort comfort) {
        prefs.edit().putString("comfort", comfort.encode()).apply();
    }

    /** SumiFlow's own light, for every reader; at first, the light the book settings had. */
    Frontlight frontlight() {
        return Frontlight.decode(prefs.getString("frontlight", Frontlight.fromComfort(prefs.getString("comfort", null)).encode()));
    }

    void saveFrontlight(Frontlight light) {
        prefs.edit().putString("frontlight", light.encode()).apply();
    }

    /** What the bar under the page shows: see {@link StatusBar}. */
    int status() {
        return StatusBar.mode(prefs.getInt("status", 0));
    }

    void saveStatus(int mode) {
        prefs.edit().putInt("status", mode).apply();
    }

    /** The tab of the top menu used last in this book, as KOReader keeps it per book. */
    int menuTab(String key) {
        return prefs.getInt("menutab:" + key, 0);
    }

    void saveMenuTab(String key, int tab) {
        prefs.edit().putInt("menutab:" + key, tab).apply();
    }

    /** The bottom menu's tab used last, for this book. */
    int configTab(String key) {
        return prefs.getInt("configtab:" + key, 0);
    }

    void saveConfigTab(String key, int tab) {
        prefs.edit().putInt("configtab:" + key, tab).apply();
    }

    /** KOReader's « Activation du menu »: with a tap, a swipe down, or both (the default). */
    MenuActivation menuActivation() {
        return MenuActivation.of(prefs.getBoolean("menu-tap", true), prefs.getBoolean("menu-swipe", true));
    }

    void saveMenuActivation(MenuActivation chosen) {
        prefs.edit().putBoolean("menu-tap", chosen.tap).putBoolean("menu-swipe", chosen.swipe).apply();
    }

    /** KOReader's « Mode d'affichage »: pages (the default) or continuous. */
    boolean scrolling() {
        return prefs.getBoolean("scroll", false);
    }

    void saveScrolling(boolean on) {
        prefs.edit().putBoolean("scroll", on).apply();
    }

    /** Null before the first reading. */
    String position(String key) {
        return prefs.getString("pos:" + key, null);
    }

    /** When the position was last saved; 0 when it was saved before times were kept. */
    long positionTime(String key) {
        return prefs.getLong("time:" + key, 0);
    }

    void savePosition(String key, String position, double progress) {
        prefs.edit().putString("pos:" + key, position).putFloat("progress:" + key, (float) progress)
                .putLong("time:" + key, System.currentTimeMillis())
                .putString("last", key).putString("recent", Recent.encode(Recent.push(recent(), key, RECENT))).apply();
    }

    /** The books and series opened last, the latest first; before the list existed, only the last one was kept. */
    List<String> recent() {
        return Recent.decode(prefs.getString("recent", prefs.getString("last", "")));
    }

    double progress(String key) {
        return prefs.getFloat("progress:" + key, 0f);
    }

    /** The book or series read last, shown first on its shelf. */
    String last() {
        return prefs.getString("last", null);
    }

    List<Bookmark> bookmarks(String key) {
        return Bookmarks.decode(prefs.getString("marks:" + key, null));
    }

    void saveBookmarks(String key, List<Bookmark> marks) {
        prefs.edit().putString("marks:" + key, Bookmarks.encode(marks)).apply();
    }

    List<Highlight> highlights(String key) {
        return Highlights.decode(prefs.getString("notes:" + key, null));
    }

    void saveHighlights(String key, List<Highlight> list) {
        prefs.edit().putString("notes:" + key, Highlights.encode(list)).apply();
    }

    /** KOReader's highlights are taken over once per book, so deleting one here does not bring it back. */
    boolean koreaderTaken(String key) {
        return prefs.getBoolean("koreader-notes:" + key, false);
    }

    void markKoreaderTaken(String key) {
        prefs.edit().putBoolean("koreader-notes:" + key, true).apply();
    }

    MangaMode mode(String key) {
        return MangaMode.decode(prefs.getString("mode:" + key, null));
    }

    void setMode(String key, MangaMode mode) {
        prefs.edit().putString("mode:" + key, mode.name()).apply();
    }

    /** How manga pages are shown, the same for every series. */
    MangaLook mangaLook() {
        return MangaLook.decode(prefs.getString("manga-look", null));
    }

    void saveMangaLook(MangaLook look) {
        prefs.edit().putString("manga-look", look.encode()).apply();
    }

    /**
     * The book or series as never opened: no place, no progress, out of the recent ones. The reading log keeps
     * the time spent on it.
     */
    void forget(String key) {
        List<String> recent = new ArrayList<>(recent());
        recent.remove(key);
        prefs.edit().remove("pos:" + key).remove("progress:" + key).remove("time:" + key)
                .putString("recent", Recent.encode(recent)).putString("last", recent.isEmpty() ? "" : recent.get(0)).apply();
    }

    /** A PDF's crop, null until found; a changed file is looked at again. */
    float[] crop(File pdf) {
        return PageCrop.decode(prefs.getString(cropKey(pdf), null));
    }

    void saveCrop(File pdf, float[] crop) {
        prefs.edit().putString(cropKey(pdf), PageCrop.encode(crop)).apply();
    }

    private static String cropKey(File pdf) {
        return "crop:" + pdf.getPath() + "|" + pdf.lastModified();
    }
}
