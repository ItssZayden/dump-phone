package ch.dumbphone.sumiflow;

import android.content.Context;
import ch.dumbphone.core.dict.Dictionaries;
import ch.dumbphone.core.dict.StarDict;
import ch.dumbphone.ui.Async;
import java.io.File;
import java.util.List;

/**
 * The dictionaries of "Dictionnaires/", opened once for the whole app: their word indexes then stay in memory
 * from one book to the next. Read off the main thread.
 */
final class Lexicon {
    private static List<StarDict> all;

    private Lexicon() {}

    static synchronized List<StarDict> all(Context context) {
        if (all == null) all = Dictionaries.open(SumiFiles.dictionaries(), cache(context));
        return all;
    }

    /** Reads every word index once in the background, so the first long press does not wait for it. */
    static void prepare(Context context) {
        Context app = context.getApplicationContext();
        Async.load(() -> Dictionaries.lookup(all(app), "a"), found -> { });
    }

    private static File cache(Context context) {
        File cache = new File(context.getCacheDir(), "dictionnaires");
        cache.mkdirs();
        return cache;
    }
}
