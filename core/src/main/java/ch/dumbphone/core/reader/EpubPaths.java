package ch.dumbphone.core.reader;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.ArrayDeque;
import java.util.Deque;

/** Paths inside an EPUB archive: links are relative to the file that holds them, and URL-encoded. */
public final class EpubPaths {
    private EpubPaths() {}

    /** Where {@code href}, written in the file at {@code from}, points inside the archive. */
    public static String resolve(String from, String href) {
        Deque<String> parts = new ArrayDeque<>();
        int slash = from.lastIndexOf('/');
        if (slash >= 0) push(parts, from.substring(0, slash));
        push(parts, decode(stripAnchor(href)));
        return joined(parts);
    }

    /** String.join needs Android 8. */
    private static String joined(Deque<String> parts) {
        StringBuilder path = new StringBuilder();
        for (String part : parts) path.append(path.length() == 0 ? "" : "/").append(part);
        return path.toString();
    }

    private static void push(Deque<String> parts, String path) {
        for (String part : path.split("/")) step(parts, part);
    }

    private static void step(Deque<String> parts, String part) {
        if (part.equals("..")) parts.pollLast();
        else if (!part.isEmpty() && !part.equals(".")) parts.addLast(part);
    }

    /** The element {@code href} names after its "#", decoded; "" when it names none. */
    public static String anchor(String href) {
        int hash = href.indexOf('#');
        return hash < 0 ? "" : decode(href.substring(hash + 1));
    }

    private static String stripAnchor(String href) {
        int hash = href.indexOf('#');
        return hash < 0 ? href : href.substring(0, hash);
    }

    private static String decode(String href) {
        try {
            return URLDecoder.decode(href.replace("+", "%2B"), "UTF-8");
        } catch (UnsupportedEncodingException | IllegalArgumentException e) {
            return href;
        }
    }
}
