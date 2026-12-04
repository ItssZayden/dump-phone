package ch.dumbphone.core.dict;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A StarDict ".idx" or ".syn" file: records of a word ending in a zero byte, then {@code tail} bytes, sorted in
 * stardict's order. Records differ in length, so the place of every {@value #PAGE}th one is kept (in memory and
 * in a cache file) to search by halves.
 */
final class WordList {
    static final int PAGE = 32;
    private static final int LONGEST_WORD = 256;
    private static final int MAGIC = 0x53465750;

    /** A word and the bytes after it. */
    static final class Record {
        final byte[] word;
        final byte[] tail;

        Record(byte[] word, byte[] tail) {
            this.word = word;
            this.tail = tail;
        }
    }

    private final File file;
    private final int tail;
    private final File cache;
    private int[] pages;

    WordList(File file, int tail, File cacheFolder) {
        this.file = file;
        this.tail = tail;
        this.cache = new File(cacheFolder,
                Integer.toHexString(file.getAbsolutePath().hashCode()) + "-" + file.length() + "-"
                        + file.lastModified() + ".pages");
    }

    /** Every record whose word is exactly {@code word}. */
    List<Record> find(byte[] word) throws IOException {
        List<Record> found = new ArrayList<>();
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            for (int page = firstPageFor(in, word); page < pages().length; page++) {
                if (collect(page(in, page), word, found)) break;
            }
        }
        return found;
    }

    /** The record at {@code index}, counting from 0. */
    Record at(int index) throws IOException {
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            if (index < 0 || index / PAGE >= pages().length) throw new IOException("no record " + index);
            List<Record> page = page(in, index / PAGE);
            if (index % PAGE >= page.size()) throw new IOException("no record " + index);
            return page.get(index % PAGE);
        }
    }

    /** Adds the page's records equal to {@code word}; true once a later word shows the rest cannot match. */
    private static boolean collect(List<Record> page, byte[] word, List<Record> found) {
        for (Record r : page) {
            int order = folded(r.word, word);
            if (order > 0) return true;
            if (Arrays.equals(r.word, word)) found.add(r);
        }
        return false;
    }

    /** The last page whose first word sorts before {@code word}: records equal to it can only start there. */
    private int firstPageFor(RandomAccessFile in, byte[] word) throws IOException {
        int low = 0;
        int high = pages().length - 1;
        while (low < high) {
            int middle = (low + high + 1) >>> 1;
            if (folded(firstWord(in, middle), word) < 0) low = middle;
            else high = middle - 1;
        }
        return low;
    }

    private byte[] firstWord(RandomAccessFile in, int page) throws IOException {
        in.seek(pages[page]);
        byte[] bytes = new byte[(int) Math.min(LONGEST_WORD, in.length() - pages[page])];
        in.readFully(bytes);
        return Arrays.copyOf(bytes, zeroAt(bytes, 0));
    }

    private List<Record> page(RandomAccessFile in, int page) throws IOException {
        long end = page + 1 < pages().length ? pages[page + 1] : in.length();
        byte[] bytes = new byte[(int) (end - pages[page])];
        in.seek(pages[page]);
        in.readFully(bytes);
        List<Record> records = new ArrayList<>();
        for (int at = 0; at < bytes.length; at = zeroAt(bytes, at) + 1 + tail) records.add(record(bytes, at));
        return records;
    }

    private Record record(byte[] bytes, int at) throws IOException {
        int zero = zeroAt(bytes, at);
        if (zero + 1 + tail > bytes.length) throw new IOException("record cut short in " + file.getName());
        return new Record(Arrays.copyOfRange(bytes, at, zero), Arrays.copyOfRange(bytes, zero + 1, zero + 1 + tail));
    }

    private static int zeroAt(byte[] bytes, int from) {
        int at = from;
        while (at < bytes.length && bytes[at] != 0) at++;
        return at;
    }

    /** stardict's order without its tie-break: ASCII letters without case, every other byte as it is. */
    static int folded(byte[] a, byte[] b) {
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            int d = lower(a[i]) - lower(b[i]);
            if (d != 0) return d;
        }
        return a.length - b.length;
    }

    private static int lower(byte b) {
        int c = b & 0xff;
        return c >= 'A' && c <= 'Z' ? c + 32 : c;
    }

    // --- the page index

    private int[] pages() throws IOException {
        if (pages == null) pages = cached();
        if (pages == null) pages = scanAndKeep();
        return pages;
    }

    private int[] cached() {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(cache)))) {
            if (in.readInt() != MAGIC || cache.length() != 8 + 4L * in.readInt()) return null;
            int[] kept = new int[(int) (cache.length() - 8) / 4];
            for (int i = 0; i < kept.length; i++) kept[i] = in.readInt();
            return kept;
        } catch (IOException none) {
            return null;
        }
    }

    private int[] scanAndKeep() throws IOException {
        int[] found = scan();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(cache)))) {
            out.writeInt(MAGIC);
            out.writeInt(found.length);
            for (int p : found) out.writeInt(p);
        } catch (IOException readOnly) {
            // searched again from the file next time
        }
        return found;
    }

    private int[] scan() throws IOException {
        Scan scan = new Scan(tail);
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[64 * 1024];
            int base = 0;
            for (int n = in.read(buffer); n != -1; n = in.read(buffer)) {
                for (int i = 0; i < n; i++) scan.take(buffer[i], base + i);
                base += n;
            }
        }
        return scan.pages();
    }

    /** Walks the file byte by byte, noting where every PAGEth record starts. */
    private static final class Scan {
        private final int tail;
        private int[] pages = new int[1024];
        private int count;
        private int records;
        private int skip;
        private boolean atStart = true;

        Scan(int tail) {
            this.tail = tail;
        }

        void take(byte b, int at) {
            if (skip > 0) {
                atStart = --skip == 0;
                return;
            }
            if (atStart) start(at);
            if (b == 0) skip = tail;
        }

        private void start(int at) {
            atStart = false;
            if (records++ % PAGE != 0) return;
            if (count == pages.length) pages = Arrays.copyOf(pages, count * 2);
            pages[count++] = at;
        }

        int[] pages() {
            return Arrays.copyOf(pages, count);
        }
    }
}
