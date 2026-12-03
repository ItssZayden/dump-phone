package ch.dumbphone.core.launcher;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** The quotes file: one "text|author" per line, in UTF-8. */
public final class Quotes {
    public static final class Quote {
        public final String text;
        public final String author;

        Quote(String text, String author) {
            this.text = text;
            this.author = author;
        }
    }

    private Quotes() {}

    public static List<Quote> read(InputStream in) throws IOException {
        List<Quote> quotes = new ArrayList<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
            if (!line.trim().isEmpty()) quotes.add(parse(line));
        }
        return quotes;
    }

    private static Quote parse(String line) {
        String[] parts = line.split("\\|", 2);
        return new Quote(parts[0], parts.length > 1 ? parts[1] : "");
    }
}
