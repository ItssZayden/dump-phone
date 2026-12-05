package ch.dumbphone.core.learn;

import ch.dumbphone.core.player.NaturalOrder;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Decks on the SD card: the text files (.tsv, .csv, .txt) of Apprendre/Cartes, which Apprendre shows and SumiFlow
 * adds words to. A deck is named after its file, without the ending.
 */
public final class DeckFiles {
    /** Under the SD card. */
    public static final String FOLDER = "Apprendre/Cartes";

    private DeckFiles() {}

    /** The decks of {@code folder}, in natural order ("Mots 9" before "Mots 10"); none when it is not there. */
    public static List<File> in(File folder) {
        List<File> decks = new ArrayList<>();
        File[] files = folder.listFiles();
        for (File f : files == null ? new File[0] : files) addIfDeck(decks, f);
        Collections.sort(decks, (a, b) -> NaturalOrder.INSTANCE.compare(a.getName(), b.getName()));
        return decks;
    }

    private static void addIfDeck(List<File> decks, File f) {
        if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).matches(".+[.](tsv|csv|txt)")) decks.add(f);
    }

    /** The names of the decks of {@code folder}, in the same order. */
    public static List<String> names(File folder) {
        List<String> names = new ArrayList<>();
        for (File deck : in(folder)) names.add(name(deck));
        return names;
    }

    public static String name(File deck) {
        return deck.getName().replaceAll("[.][A-Za-z]+$", "");
    }

    /** The deck of {@code folder} with this name, whatever its ending; else the file of a new one. */
    public static File find(File folder, String name) {
        for (File deck : in(folder)) {
            if (name(deck).equals(name)) return deck;
        }
        return named(folder, name);
    }

    /** The file of a deck with this name; tabs, slashes and the like in the name become spaces. */
    public static File named(File folder, String name) {
        return new File(folder, name.replaceAll("[\\\\/:*?\"<>|\\s]+", " ").trim() + ".tsv");
    }
}
