package ch.dumbphone.core.notes;

import java.text.Normalizer;
import java.util.Locale;

/** Finds notes the way people type: "noel" finds "Noël". */
public final class NoteSearch {
    private NoteSearch() {}

    public static boolean matches(String content, String query) {
        return plain(content).contains(plain(query).trim());
    }

    private static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.FRENCH);
    }
}
