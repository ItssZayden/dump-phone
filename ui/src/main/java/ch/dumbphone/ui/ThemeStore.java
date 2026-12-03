package ch.dumbphone.ui;

import android.os.Environment;
import ch.dumbphone.core.theme.ThemeChoice;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * The theme lives in one small file on the SD card, so the three apps share it.
 * Only the launcher writes it; the journal and the player read it.
 */
public final class ThemeStore {
    private ThemeStore() {}

    private static File file() {
        return new File(Environment.getExternalStorageDirectory(), ".dumbphone/theme.txt");
    }

    public static ThemeChoice read() {
        try (InputStream in = new FileInputStream(file())) {
            byte[] bytes = new byte[64];
            int n = in.read(bytes);
            return ThemeChoice.decode(new String(bytes, 0, Math.max(n, 0), "UTF-8"));
        } catch (IOException missing) {
            return ThemeChoice.DEFAULT;
        }
    }

    public static void write(ThemeChoice choice) throws IOException {
        File file = file();
        file.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(choice.encode().getBytes("UTF-8"));
        }
    }
}
