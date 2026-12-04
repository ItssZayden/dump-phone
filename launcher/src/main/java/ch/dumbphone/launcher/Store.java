package ch.dumbphone.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import ch.dumbphone.core.launcher.AppEntry;
import ch.dumbphone.core.launcher.DrawerAction;
import ch.dumbphone.core.launcher.FirstRun;
import ch.dumbphone.core.launcher.Pins;
import ch.dumbphone.core.launcher.QuoteSize;
import ch.dumbphone.core.notes.NoteFont;
import ch.dumbphone.core.notes.NoteSize;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The launcher's saved choices: pinned and hidden apps, the quote, and how notes look. */
final class Store implements DrawerAction.Target {
    private static final String PINS = "pins";
    private static final String HIDDEN = "hidden";
    private static final String QUOTE = "quote";
    private static final String QUOTE_SIZE = "quoteSize";
    private static final String PINNED_NOTES = "pinnedNotes";
    private static final String REPLACED_HIDDEN = "replacedHidden";
    private static final String KOREADER_REPLACED = "koreaderReplaced";
    private static final String NOTE_SIZE = "noteSize";
    private static final String NOTE_FONT = "noteFont";

    private final SharedPreferences prefs;

    Store(Context context) {
        prefs = context.getSharedPreferences("launcher", Context.MODE_PRIVATE);
    }

    /**
     * Fills pins and hidden apps the first time the launcher runs, then lets replaced apps step aside, each
     * once: they come after, so the first filling does not undo them.
     */
    void seedIfNew(List<AppEntry> installed) {
        seedPinsAndHidden(installed);
        hideReplacedOnce(installed);
        koreaderStepsAsideOnce(installed);
    }

    private void seedPinsAndHidden(List<AppEntry> installed) {
        if (prefs.contains(PINS)) return;
        prefs.edit()
                .putString(PINS, Pins.encode(FirstRun.pins(installed)))
                .putStringSet(HIDDEN, FirstRun.hidden(installed))
                .apply();
    }

    /** AntennaPod, Vinyl and KISS step aside once Onde and this launcher do their job; shown again on request. */
    private void hideReplacedOnce(List<AppEntry> installed) {
        if (prefs.getBoolean(REPLACED_HIDDEN, false)) return;
        prefs.edit().putStringSet(HIDDEN, hiddenWith(FirstRun.replaced(installed))).putBoolean(REPLACED_HIDDEN, true).apply();
    }

    /** KOReader steps aside once for SumiFlow, in Onde: Onde takes its pin; KOReader can be shown again. */
    private void koreaderStepsAsideOnce(List<AppEntry> installed) {
        if (prefs.getBoolean(KOREADER_REPLACED, false)) return;
        prefs.edit()
                .putString(PINS, Pins.encode(FirstRun.ondeForKoreader(pins(), installed)))
                .putStringSet(HIDDEN, hiddenWith(FirstRun.koreader(installed)))
                .putBoolean(KOREADER_REPLACED, true)
                .apply();
    }

    private Set<String> hiddenWith(Set<String> more) {
        Set<String> hidden = hidden();
        hidden.addAll(more);
        return hidden;
    }

    List<String> pins() {
        return Pins.decode(prefs.getString(PINS, ""));
    }

    @Override public void togglePin(String key) {
        prefs.edit().putString(PINS, Pins.encode(Pins.toggle(pins(), key))).apply();
    }

    /** The user's own quote; empty for the quote of the day; null when never set. */
    String quote() {
        return prefs.getString(QUOTE, null);
    }

    void setQuote(String text) {
        prefs.edit().putString(QUOTE, text).apply();
    }

    QuoteSize quoteSize() {
        return QuoteSize.decode(prefs.getString(QUOTE_SIZE, null));
    }

    void setQuoteSize(QuoteSize size) {
        prefs.edit().putString(QUOTE_SIZE, size.name()).apply();
    }

    Set<String> hidden() {
        return set(HIDDEN);
    }

    @Override public void setHidden(String key, boolean hide) {
        editSet(HIDDEN, key, hide);
    }

    /** File names of the notes pinned on top of the list. */
    Set<String> pinnedNotes() {
        return set(PINNED_NOTES);
    }

    void togglePinnedNote(String name) {
        editSet(PINNED_NOTES, name, !pinnedNotes().contains(name));
    }

    NoteSize noteSize() {
        return NoteSize.decode(prefs.getString(NOTE_SIZE, null));
    }

    void setNoteSize(NoteSize size) {
        prefs.edit().putString(NOTE_SIZE, size.name()).apply();
    }

    NoteFont noteFont() {
        return NoteFont.decode(prefs.getString(NOTE_FONT, null));
    }

    void setNoteFont(NoteFont font) {
        prefs.edit().putString(NOTE_FONT, font.name()).apply();
    }

    private Set<String> set(String key) {
        return new HashSet<>(prefs.getStringSet(key, new HashSet<String>()));
    }

    private void editSet(String key, String item, boolean add) {
        Set<String> items = set(key);
        if (add) items.add(item); else items.remove(item);
        prefs.edit().putStringSet(key, items).apply();
    }
}
