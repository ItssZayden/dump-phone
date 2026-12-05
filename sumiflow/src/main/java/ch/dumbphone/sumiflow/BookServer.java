package ch.dumbphone.sumiflow;

import android.content.res.AssetManager;
import android.net.Uri;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import ch.dumbphone.core.reader.HeadInjection;
import ch.dumbphone.core.reader.HtmlHyphenation;
import ch.dumbphone.core.reader.Hyphenator;
import ch.dumbphone.core.reader.ReaderMime;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Feeds the browser engine from the EPUB archive, as if the book were a web site at {@link #HOST}.
 * Chapters get SumiFlow's style sheet and page script; nothing ever goes to the network.
 */
final class BookServer extends WebViewClient {
    static final String HOST = "http://sumiflow.book/";
    private static final String OWN = "__sumiflow/";
    private static final String EXTRA = "<link rel=\"stylesheet\" type=\"text/css\" href=\"/__sumiflow/style.css\"/>"
            + "<script type=\"text/javascript\" src=\"/__sumiflow/pager.js\"></script>";

    /** The current style sheet; it follows the settings and the theme. */
    interface Style {
        String css();
    }

    private final EpubBook book;
    private final AssetManager assets;
    private final Style style;
    /** Null for a book shown without hyphenation. */
    private final Hyphenator hyphens;

    BookServer(EpubBook book, AssetManager assets, Style style) {
        this.book = book;
        this.assets = assets;
        this.style = style;
        this.hyphens = FrenchHyphens.forBook(assets, book.pack.language);
    }

    @SuppressWarnings("deprecation") // the request-object version needs Android 5
    @Override public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
        try {
            return serve(pathOf(url));
        } catch (IOException missing) {
            return empty();
        }
    }

    /** The archive path a URL names; anything off the book's host gets nothing. */
    private static String pathOf(String url) {
        return url.startsWith(HOST) ? Uri.decode(url.substring(HOST.length()).replaceAll("[?#].*$", "")) : "";
    }

    private WebResourceResponse serve(String path) throws IOException {
        if (path.startsWith(OWN)) return own(path.substring(OWN.length()));
        return fromBook(path);
    }

    private WebResourceResponse fromBook(String path) throws IOException {
        return ReaderMime.isPage(path) ? chapter(path) : stream(ReaderMime.of(path), book.open(path));
    }

    private WebResourceResponse own(String name) throws IOException {
        if (name.equals("style.css")) return text("text/css", style.css());
        return stream(ReaderMime.of(name), assets.open(ownAsset(name)));
    }

    /** The page script, or a font: Inter comes with the shared look, Noto Serif with SumiFlow. */
    private static String ownAsset(String name) {
        String file = name.substring(name.lastIndexOf('/') + 1);
        return file.endsWith(".js") ? "sumiflow/" + file : fontAsset(file);
    }

    private static String fontAsset(String file) {
        return (file.startsWith("Inter") ? "fonts/" : "sumiflow/fonts/") + file;
    }

    private WebResourceResponse chapter(String path) throws IOException {
        return text(ReaderMime.of(path), HeadInjection.into(hyphenated(book.text(path)), EXTRA));
    }

    /** Soft hyphens in words of five letters or more; one chapter at a time, as the patterns are shared. */
    private String hyphenated(String html) {
        if (hyphens == null) return html;
        synchronized (hyphens) {
            return HtmlHyphenation.soften(html, hyphens, 5);
        }
    }

    private static WebResourceResponse text(String mime, String body) throws IOException {
        return stream(mime, new ByteArrayInputStream(body.getBytes("UTF-8")));
    }

    private static WebResourceResponse stream(String mime, InputStream in) {
        return new WebResourceResponse(mime, "UTF-8", in);
    }

    /** A missing file (an Inter italic, a broken image link) answers empty instead of trying the network. */
    private static WebResourceResponse empty() {
        return stream("text/plain", new ByteArrayInputStream(new byte[0]));
    }
}
