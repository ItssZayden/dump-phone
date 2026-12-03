package ch.dumbphone.ui;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Reading whole files and streams, shared by the apps. */
public final class Streams {
    private Streams() {}

    /** The whole file as UTF-8 text; empty when it is missing or unreadable. */
    public static String text(File file) {
        try (InputStream in = new FileInputStream(file)) {
            return new String(readAll(in), "UTF-8");
        } catch (IOException missing) {
            return "";
        }
    }

    public static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        copy(in, out);
        return out.toByteArray();
    }

    public static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[16 * 1024];
        for (int n = in.read(buffer); n > 0; n = in.read(buffer)) out.write(buffer, 0, n);
    }
}
