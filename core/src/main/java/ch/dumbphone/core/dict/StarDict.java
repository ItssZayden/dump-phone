package ch.dumbphone.core.dict;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One StarDict dictionary: "name.ifo" (its title and settings), "name.idx" (headwords, sorted, each with the
 * place of its definition), "name.syn" (optional: other forms, each with the number of a headword) and
 * "name.dict.dz" or "name.dict" (the definitions).
 */
public final class StarDict {
    private static final Charset UTF8 = Charset.forName("UTF-8");

    public final String name;
    final String lang;
    private final WordList idx;
    private final WordList syn;
    private final DictData dict;
    private final boolean wideOffsets;

    private StarDict(String name, String lang, WordList idx, WordList syn, DictData dict, boolean wideOffsets) {
        this.name = name;
        this.lang = lang;
        this.idx = idx;
        this.syn = syn;
        this.dict = dict;
        this.wideOffsets = wideOffsets;
    }

    /** The dictionary in {@code folder}, or null if it holds none; word indexes are kept in {@code cache}. */
    public static StarDict open(File folder, File cache) throws IOException {
        File ifo = withEnding(folder, ".ifo");
        if (ifo == null) return null;
        String info = new String(readAll(ifo), UTF8);
        String base = ifo.getPath().substring(0, ifo.getPath().length() - ".ifo".length());
        boolean wide = "64".equals(field(info, "idxoffsetbits"));
        File synFile = new File(base + ".syn");
        File dz = new File(base + ".dict.dz");
        return new StarDict(field(info, "bookname"), field(info, "lang"),
                new WordList(new File(base + ".idx"), wide ? 12 : 8, cache),
                synFile.exists() ? new WordList(synFile, 4, cache) : null,
                DictData.open(dz.exists() ? dz : new File(base + ".dict")), wide);
    }

    /** The entries for a word picked on the page, from its first group of spellings this dictionary knows. */
    public synchronized List<Definition> lookup(String picked) throws IOException {
        for (List<String> spellings : DictionaryWord.candidates(picked)) {
            List<WordList.Record> entries = new ArrayList<>();
            for (String spelling : spellings) addEntries(entries, spelling.getBytes(UTF8));
            if (!entries.isEmpty()) return definitions(entries);
        }
        return new ArrayList<>();
    }

    /** The headwords spelled {@code word}, and those its other forms lead to. */
    private void addEntries(List<WordList.Record> entries, byte[] word) throws IOException {
        for (WordList.Record entry : idx.find(word)) addOnce(entries, entry);
        for (WordList.Record form : syn == null ? new ArrayList<WordList.Record>() : syn.find(word)) {
            addOnce(entries, idx.at(bigEndian(form.tail, 0, 4)));
        }
    }

    private List<Definition> definitions(List<WordList.Record> entries) throws IOException {
        List<Definition> found = new ArrayList<>();
        for (WordList.Record entry : entries) found.add(definition(entry));
        return found;
    }

    private static void addOnce(List<WordList.Record> entries, WordList.Record entry) {
        for (WordList.Record e : entries) {
            if (Arrays.equals(e.tail, entry.tail)) return;
        }
        entries.add(entry);
    }

    private Definition definition(WordList.Record entry) throws IOException {
        int sizeAt = wideOffsets ? 8 : 4;
        long offset = wideOffsets ? bigEndianLong(entry.tail) : bigEndian(entry.tail, 0, 4) & 0xffffffffL;
        byte[] text = dict.read(offset, bigEndian(entry.tail, sizeAt, 4));
        return new Definition(name, new String(entry.word, UTF8), new String(text, UTF8));
    }

    private static long bigEndianLong(byte[] bytes) {
        return (long) bigEndian(bytes, 0, 4) << 32 | bigEndian(bytes, 4, 4) & 0xffffffffL;
    }

    private static int bigEndian(byte[] bytes, int from, int size) {
        int value = 0;
        for (int i = from; i < from + size; i++) value = value << 8 | bytes[i] & 0xff;
        return value;
    }

    /** "key=value" from the .ifo file; empty when missing. */
    static String field(String info, String key) {
        for (String line : info.split("\n")) {
            if (line.startsWith(key + "=")) return line.substring(key.length() + 1).trim();
        }
        return "";
    }

    private static File withEnding(File folder, String ending) {
        File[] files = folder.listFiles();
        for (File f : files == null ? new File[0] : files) {
            if (f.getName().endsWith(ending)) return f;
        }
        return null;
    }

    private static byte[] readAll(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int n = in.read(buffer); n > 0; n = in.read(buffer)) out.write(buffer, 0, n);
            return out.toByteArray();
        }
    }
}
