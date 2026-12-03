package ch.dumbphone.sumiflow;

import android.content.res.AssetManager;
import ch.dumbphone.core.reader.HtmlHyphenation;
import ch.dumbphone.core.reader.Hyphenator;
import ch.dumbphone.ui.Streams;
import java.io.IOException;
import java.io.InputStream;

/**
 * The French hyphenation patterns (KOReader's adaptation of TeX's hyph-fr), read once. French
 * typography keeps at least two letters before a break and three after it.
 */
final class FrenchHyphens {
    private static Hyphenator loaded;

    private FrenchHyphens() {}

    /** Null for a book in another language: it is shown without breaks. */
    static Hyphenator forBook(AssetManager assets, String language) {
        return HtmlHyphenation.isFrench(language) ? get(assets) : null;
    }

    private static synchronized Hyphenator get(AssetManager assets) {
        if (loaded == null) loaded = Hyphenator.parse(patterns(assets), 2, 3);
        return loaded;
    }

    private static String patterns(AssetManager assets) {
        try (InputStream in = assets.open("sumiflow/hyph/French.pattern")) {
            return new String(Streams.readAll(in), "UTF-8");
        } catch (IOException missing) {
            return "";
        }
    }
}
