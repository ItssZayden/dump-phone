package ch.dumbphone.sumiflow;

import ch.dumbphone.ui.Streams;
import java.io.IOException;
import java.io.InputStream;

/**
 * The network, lent by the app that holds SumiFlow: Onde gives its own (modern TLS on Android 4.4) when it starts.
 * Without it, every request fails as when the phone is offline.
 */
public final class Online {
    /** Opens a URL and gives its body. */
    public interface Web {
        InputStream open(String url) throws IOException;
    }

    private static volatile Web web = url -> {
        throw new IOException("Pas de réseau");
    };

    private Online() {}

    public static void use(Web given) {
        web = given;
    }

    /** The body of {@code url} as text. Off the main thread. */
    static String text(String url) throws IOException {
        try (InputStream in = web.open(url)) {
            return new String(Streams.readAll(in), "UTF-8");
        }
    }
}
