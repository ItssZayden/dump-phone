package ch.dumbphone.core.reader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Manga scans sold as EPUB: each page of the book is one image and no text. Such a book is read as a series of
 * pictures, not laid out as text.
 */
public final class ImagePages {
    /** An {@code <img src>}, or an SVG {@code <image href>} or {@code xlink:href}, as most covers are drawn. */
    private static final Pattern IMAGE = Pattern.compile(
            "(?is)<(?:img\\b[^>]*?\\ssrc|image\\b[^>]*?\\s(?:xlink:)?href)\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Pattern IMAGE_TAG = Pattern.compile("(?i)<(img|image)\\b");
    /** The fallback of an {@code <ops:switch>}: a smaller copy of the SVG page, for readers without SVG. */
    private static final Pattern FALLBACK = Pattern.compile("(?is)<ops:default\\b.*?</ops:default>");
    private static final Pattern TAG_OR_ENTITY = Pattern.compile("<[^>]*>|&[^;\\s]*;");

    private ImagePages() {}

    /** The archive path of the page's one image, when it has no text; else null. */
    public static String image(String xhtml, String xhtmlPath) {
        String body = body(xhtml);
        Matcher image = IMAGE.matcher(body);
        boolean alone = count(IMAGE_TAG.matcher(body)) == 1 && image.find() && isBlank(body);
        return alone ? EpubPaths.resolve(xhtmlPath, image.group(1)) : null;
    }

    /**
     * The images of a book's pages in reading order, blank pages left out. Empty when one page has text, or when
     * there is no image at all: the book is then laid out as text.
     */
    public static List<String> of(List<String> paths, List<String> texts) {
        List<String> images = new ArrayList<>();
        for (int i = 0; i < paths.size(); i++) addUnlessEmpty(images, body(texts.get(i)), paths.get(i));
        return images.contains(null) || images.isEmpty() ? Collections.<String>emptyList() : images;
    }

    /** A page with text or an unreadable image adds null, which makes the book one of text. */
    private static void addUnlessEmpty(List<String> images, String body, String path) {
        if (!isEmpty(body)) images.add(image(body, path));
    }

    private static boolean isEmpty(String body) {
        return isBlank(body) && !IMAGE_TAG.matcher(body).find();
    }

    private static String body(String xhtml) {
        return FALLBACK.matcher(xhtml.substring(Math.max(0, xhtml.indexOf("<body")))).replaceAll("");
    }

    private static boolean isBlank(String body) {
        return TAG_OR_ENTITY.matcher(body).replaceAll("").trim().isEmpty();
    }

    private static int count(Matcher m) {
        int n = 0;
        while (m.find()) n++;
        return n;
    }
}
