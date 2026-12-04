package ch.dumbphone.core.dict;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The dictionaries of a folder, one per subfolder: those from a language into itself first, then by title. */
public final class Dictionaries {
    private Dictionaries() {}

    public static List<StarDict> open(File root, File cache) {
        List<StarDict> all = new ArrayList<>();
        File[] folders = root.listFiles();
        for (File folder : folders == null ? new File[0] : folders) addIfDictionary(all, folder, cache);
        Collections.sort(all, (a, b) -> {
            int kind = Boolean.compare(!monolingual(a.lang), !monolingual(b.lang));
            return kind != 0 ? kind : a.name.compareToIgnoreCase(b.name);
        });
        return all;
    }

    private static void addIfDictionary(List<StarDict> all, File folder, File cache) {
        try {
            StarDict dict = StarDict.open(folder, cache);
            if (dict != null) all.add(dict);
        } catch (IOException unreadable) {
            // the other dictionaries still answer
        }
    }

    /** "fr-fr": a dictionary that explains words in their own language. */
    static boolean monolingual(String lang) {
        String[] sides = lang.split("-");
        return sides.length == 2 && sides[0].equalsIgnoreCase(sides[1]);
    }

    /** Every dictionary's entries for the word, in the dictionaries' order; one that fails is left out. */
    public static List<Definition> lookup(List<StarDict> all, String picked) {
        List<Definition> found = new ArrayList<>();
        for (StarDict dict : all) addFrom(found, dict, picked);
        return found;
    }

    private static void addFrom(List<Definition> found, StarDict dict, String picked) {
        try {
            found.addAll(dict.lookup(picked));
        } catch (IOException unreadable) {
            // the other dictionaries still answer
        }
    }
}
