package ch.dumbphone.ui;

import android.content.SharedPreferences;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import ch.dumbphone.core.reader.KeptPrefs;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * A copy of an app's settings on the SD card (positions, highlights, pinned apps...), so that they survive a new
 * install: the app must be removed before it is installed from another computer. The copy is written a little after
 * each change; when the app starts with no settings at all, they are taken from it.
 */
public final class PrefsCopy implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final long WAIT_MS = 2000;
    /** Held here, one per copy: the settings only hold their listeners weakly. */
    private static final Map<String, PrefsCopy> ATTACHED = new HashMap<>();

    private final SharedPreferences prefs;
    private final File file;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable save = this::save;

    private PrefsCopy(SharedPreferences prefs, File file) {
        this.prefs = prefs;
        this.file = file;
    }

    /** "/sdcard/.dumbphone/{name}-reglages.tsv". */
    public static File file(String name) {
        return new File(Environment.getExternalStorageDirectory(), ".dumbphone/" + name + "-reglages.tsv");
    }

    /** Once per run of the app: takes the copy back into empty settings, or makes the first copy, then keeps it up to date. */
    public static synchronized void attach(SharedPreferences prefs, String name) {
        if (ATTACHED.containsKey(name)) return;
        PrefsCopy copy = new PrefsCopy(prefs, file(name));
        ATTACHED.put(name, copy);
        copy.start();
        prefs.registerOnSharedPreferenceChangeListener(copy);
    }

    /** Empty settings come back from the copy; settings with no copy yet get one now. */
    private void start() {
        if (prefs.getAll().isEmpty()) restore();
        else if (!file.exists()) save();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences changed, String key) {
        handler.removeCallbacks(save);
        handler.postDelayed(save, WAIT_MS);
    }

    /** The settings are read here, the file written off the main thread. */
    private void save() {
        String text = KeptPrefs.format(prefs.getAll());
        new Thread(() -> write(file, text)).start();
    }

    /** Written beside, then renamed: a copy cut short never replaces a whole one. */
    private static void write(File file, String text) {
        File next = new File(file.getPath() + ".nouveau");
        file.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(next)) {
            out.write(text.getBytes("UTF-8"));
        } catch (IOException full) {
            return;
        }
        next.renameTo(file);
    }

    private void restore() {
        SharedPreferences.Editor editor = prefs.edit();
        for (Map.Entry<String, Object> e : KeptPrefs.parse(Streams.text(file)).entrySet()) {
            put(editor, e.getKey(), e.getValue());
        }
        editor.apply();
    }

    private static void put(SharedPreferences.Editor editor, String key, Object value) {
        if (value instanceof String) editor.putString(key, (String) value);
        else if (value instanceof Set) putTexts(editor, key, value);
        else putOther(editor, key, value);
    }

    @SuppressWarnings("unchecked")
    private static void putTexts(SharedPreferences.Editor editor, String key, Object value) {
        editor.putStringSet(key, (Set<String>) value);
    }

    private static void putOther(SharedPreferences.Editor editor, String key, Object value) {
        if (value instanceof Boolean) editor.putBoolean(key, (Boolean) value);
        else putNumber(editor, key, value);
    }

    private static void putNumber(SharedPreferences.Editor editor, String key, Object value) {
        if (value instanceof Integer) editor.putInt(key, (Integer) value);
        else if (value instanceof Long) editor.putLong(key, (Long) value);
        else editor.putFloat(key, (Float) value);
    }
}
