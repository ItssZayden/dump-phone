package ch.dumbphone.core.dict;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** A StarDict ".dict" file, plain or dictzip-compressed (".dict.dz"): the definitions, read by place. */
abstract class DictData {
    static DictData open(File file) {
        return file.getName().endsWith(".dz") ? new Dictzip(file) : new Plain(file);
    }

    abstract byte[] read(long offset, int size) throws IOException;

    private static final class Plain extends DictData {
        private final File file;

        Plain(File file) {
            this.file = file;
        }

        @Override byte[] read(long offset, int size) throws IOException {
            try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
                byte[] out = new byte[size];
                in.seek(offset);
                in.readFully(out);
                return out;
            }
        }
    }

    /**
     * gzip whose extra field "RA" lists the compressed size of every chunk: each chunk of {@code chunkLength}
     * bytes was flushed on its own, so it inflates without the ones before it.
     */
    private static final class Dictzip extends DictData {
        private static final int FEXTRA = 4;
        private static final int FNAME = 8;
        private static final int FCOMMENT = 16;
        private static final int FHCRC = 2;

        private final File file;
        private int chunkLength;
        private long[] starts;

        Dictzip(File file) {
            this.file = file;
        }

        @Override byte[] read(long offset, int size) throws IOException {
            try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
                readHeader(in);
                int first = (int) (offset / chunkLength);
                int last = (int) ((offset + size - 1) / chunkLength);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                for (int c = first; c <= last; c++) out.write(chunk(in, c));
                int from = (int) (offset - (long) first * chunkLength);
                return slice(out.toByteArray(), from, size);
            }
        }

        private static byte[] slice(byte[] bytes, int from, int size) throws IOException {
            if (from + size > bytes.length) throw new IOException("definition past the end of the dictionary");
            return Arrays.copyOfRange(bytes, from, from + size);
        }

        private byte[] chunk(RandomAccessFile in, int c) throws IOException {
            if (c + 1 >= starts.length) throw new IOException("no chunk " + c);
            byte[] packed = new byte[(int) (starts[c + 1] - starts[c])];
            in.seek(starts[c]);
            in.readFully(packed);
            return inflate(packed);
        }

        private byte[] inflate(byte[] packed) throws IOException {
            Inflater inflater = new Inflater(true);
            try {
                inflater.setInput(packed);
                byte[] out = new byte[chunkLength];
                int n = 0;
                while (n < out.length && !inflater.needsInput() && !inflater.finished()) {
                    n += inflater.inflate(out, n, out.length - n);
                }
                return Arrays.copyOf(out, n);
            } catch (DataFormatException broken) {
                throw new IOException(broken);
            } finally {
                inflater.end();
            }
        }

        private void readHeader(RandomAccessFile in) throws IOException {
            if (starts != null) return;
            byte[] fixed = new byte[10];
            in.readFully(fixed);
            if ((fixed[0] & 0xff) != 0x1f || (fixed[1] & 0xff) != 0x8b || (fixed[3] & FEXTRA) == 0) {
                throw new IOException("not a dictzip file");
            }
            long[] sizes = chunkSizes(in);
            skipNames(in, fixed[3]);
            starts = new long[sizes.length + 1];
            starts[0] = in.getFilePointer();
            for (int i = 0; i < sizes.length; i++) starts[i + 1] = starts[i] + sizes[i];
        }

        /** Reads the extra field, keeping the "RA" subfield's chunk sizes. */
        private long[] chunkSizes(RandomAccessFile in) throws IOException {
            long end = littleShort(in) + in.getFilePointer();
            long[] sizes = null;
            while (in.getFilePointer() + 4 <= end) {
                boolean ra = in.read() == 'R' & in.read() == 'A';
                int length = littleShort(in);
                long next = in.getFilePointer() + length;
                if (ra) sizes = randomAccess(in);
                in.seek(next);
            }
            in.seek(end);
            if (sizes == null) throw new IOException("dictzip without chunk list");
            return sizes;
        }

        private long[] randomAccess(RandomAccessFile in) throws IOException {
            littleShort(in);
            chunkLength = littleShort(in);
            long[] sizes = new long[littleShort(in)];
            for (int i = 0; i < sizes.length; i++) sizes[i] = littleShort(in);
            return sizes;
        }

        private static void skipNames(RandomAccessFile in, int flags) throws IOException {
            if ((flags & FNAME) != 0) skipText(in);
            if ((flags & FCOMMENT) != 0) skipText(in);
            if ((flags & FHCRC) != 0) in.skipBytes(2);
        }

        private static void skipText(RandomAccessFile in) throws IOException {
            while (in.readUnsignedByte() != 0) continue;
        }

        private static int littleShort(RandomAccessFile in) throws IOException {
            int low = in.readUnsignedByte();
            return low | in.readUnsignedByte() << 8;
        }
    }
}
