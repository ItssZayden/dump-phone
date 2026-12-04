package ch.dumbphone.core.dict;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/** Writes small StarDict dictionaries the way stardict's own tools lay them out. */
final class StarDictFixture {
    private final Map<String, String> words = new LinkedHashMap<>();
    private final Map<String, String> synonyms = new LinkedHashMap<>();
    private final Map<String, Integer> pointers = new LinkedHashMap<>();
    private int cut;
    private String name = "Test";
    private String lang = "fr-fr";
    private boolean zipped = true;
    private boolean wideOffsets;
    private int chunk = 16;

    StarDictFixture word(String word, String definition) {
        words.put(word, definition);
        return this;
    }

    /** {@code form} leads to the entry of {@code word}. */
    StarDictFixture synonym(String form, String word) {
        synonyms.put(form, word);
        return this;
    }

    /** {@code form} leads to the headword numbered {@code index}, even when there is no such headword. */
    StarDictFixture pointer(String form, int index) {
        pointers.put(form, index);
        return this;
    }

    /** The word index loses its last {@code bytes} bytes, as when a copy stopped early. */
    StarDictFixture cutShortBy(int bytes) {
        cut = bytes;
        return this;
    }

    StarDictFixture named(String name, String lang) {
        this.name = name;
        this.lang = lang;
        return this;
    }

    StarDictFixture plain() {
        zipped = false;
        return this;
    }

    StarDictFixture wideOffsets() {
        wideOffsets = true;
        return this;
    }

    File writeTo(File folder) throws IOException {
        folder.mkdirs();
        List<String> sorted = new ArrayList<>(words.keySet());
        sorted.sort(StarDictFixture::stardictOrder);
        ByteArrayOutputStream dict = new ByteArrayOutputStream();
        ByteArrayOutputStream idx = new ByteArrayOutputStream();
        for (String w : sorted) {
            byte[] definition = utf8(words.get(w));
            idx.write(utf8(w));
            idx.write(0);
            if (wideOffsets) idx.write(bigEndian(0, 4));
            idx.write(bigEndian(dict.size(), 4));
            idx.write(bigEndian(definition.length, 4));
            dict.write(definition);
        }
        byte[] syn = syn(sorted);
        write(new File(folder, "test.idx"), Arrays.copyOf(idx.toByteArray(), idx.size() - cut));
        if (syn.length > 0) write(new File(folder, "test.syn"), syn);
        if (zipped) write(new File(folder, "test.dict.dz"), dictzip(dict.toByteArray(), chunk));
        else write(new File(folder, "test.dict"), dict.toByteArray());
        String ifo = "StarDict's dict ifo file\nversion=3.0.0\nbookname=" + name + "\nwordcount=" + sorted.size()
                + "\nidxfilesize=" + idx.size() + "\nsametypesequence=h\n"
                + (wideOffsets ? "idxoffsetbits=64\n" : "") + "lang=" + lang + "\n";
        write(new File(folder, "test.ifo"), utf8(ifo));
        return folder;
    }

    /** The other forms, sorted, each with the number of its headword among {@code sorted}. */
    private byte[] syn(List<String> sorted) throws IOException {
        Map<String, Integer> numbers = new LinkedHashMap<>(pointers);
        for (Map.Entry<String, String> s : synonyms.entrySet()) numbers.put(s.getKey(), sorted.indexOf(s.getValue()));
        List<String> forms = new ArrayList<>(numbers.keySet());
        forms.sort(StarDictFixture::stardictOrder);
        ByteArrayOutputStream syn = new ByteArrayOutputStream();
        for (String form : forms) {
            syn.write(utf8(form));
            syn.write(0);
            syn.write(bigEndian(numbers.get(form), 4));
        }
        return syn.toByteArray();
    }

    /** stardict_strcmp: ASCII letters compared without case first, then byte by byte. */
    static int stardictOrder(String a, String b) {
        int folded = compareBytes(asciiLower(utf8(a)), asciiLower(utf8(b)));
        return folded != 0 ? folded : compareBytes(utf8(a), utf8(b));
    }

    private static byte[] asciiLower(byte[] bytes) {
        byte[] out = bytes.clone();
        for (int i = 0; i < out.length; i++) if (out[i] >= 'A' && out[i] <= 'Z') out[i] += 32;
        return out;
    }

    private static int compareBytes(byte[] a, byte[] b) {
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            int d = (a[i] & 0xff) - (b[i] & 0xff);
            if (d != 0) return d;
        }
        return a.length - b.length;
    }

    /** gzip with dictzip's "RA" field: each chunk of {@code chunk} bytes can be inflated on its own. */
    static byte[] dictzip(byte[] data, int chunk) throws IOException {
        return dictzip(data, chunk, "test.dict");
    }

    /** {@code fileName}: the original file's name kept in the header; null for a header without one. */
    static byte[] dictzip(byte[] data, int chunk, String fileName) throws IOException {
        List<byte[]> parts = new ArrayList<>();
        Deflater deflater = new Deflater(9, true);
        for (int at = 0; at < data.length; at += chunk) {
            int end = Math.min(data.length, at + chunk);
            deflater.setInput(data, at, end - at);
            if (end == data.length) deflater.finish();
            parts.add(drain(deflater, end == data.length ? Deflater.NO_FLUSH : Deflater.FULL_FLUSH));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {0x1f, (byte) 0x8b, 8, (byte) (fileName == null ? 4 : 4 | 8), 0, 0, 0, 0, 2, 3});
        int extra = 6 + 2 * parts.size();
        out.write(littleEndian(extra + 4, 2));
        out.write('R');
        out.write('A');
        out.write(littleEndian(extra, 2));
        out.write(littleEndian(1, 2));
        out.write(littleEndian(chunk, 2));
        out.write(littleEndian(parts.size(), 2));
        for (byte[] part : parts) out.write(littleEndian(part.length, 2));
        if (fileName != null) {
            out.write(utf8(fileName));
            out.write(0);
        }
        for (byte[] part : parts) out.write(part);
        CRC32 crc = new CRC32();
        crc.update(data);
        out.write(littleEndian((int) crc.getValue(), 4));
        out.write(littleEndian(data.length, 4));
        return out.toByteArray();
    }

    private static byte[] drain(Deflater deflater, int flush) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[256];
        int n;
        while ((n = deflater.deflate(buffer, 0, buffer.length, flush)) > 0) out.write(buffer, 0, n);
        return out.toByteArray();
    }

    private static byte[] bigEndian(int value, int size) {
        byte[] out = new byte[size];
        for (int i = 0; i < size; i++) out[size - 1 - i] = (byte) (value >>> (8 * i));
        return out;
    }

    private static byte[] littleEndian(int value, int size) {
        byte[] out = new byte[size];
        for (int i = 0; i < size; i++) out[i] = (byte) (value >>> (8 * i));
        return out;
    }

    static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    static void write(File file, byte[] bytes) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
        }
    }
}
