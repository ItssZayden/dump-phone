package ch.dumbphone.player;

import android.content.Context;
import org.conscrypt.Conscrypt;
import ch.dumbphone.core.podcast.Redirects;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * HTTP for Android 4.4: TLS comes from the bundled Conscrypt (TLS 1.3, AES-GCM, ChaCha20, which the phone's
 * own TLS lacks and some hosts require), up-to-date Mozilla root certificates are trusted (the phone's list dates from 2014), redirects between
 * http and https are followed, and plain http is the last resort when a server still refuses the secure
 * connection. Podcasts are public files, so the fallback exposes nothing private.
 */
final class Net {
    private static final int MAX_REDIRECTS = 6;
    private static final int TIMEOUT_MS = 20_000;
    private static SSLSocketFactory tls;

    private Net() {}

    /** The body of {@code url}, with its length in {@code length[0]} (-1 when unknown). */
    static InputStream open(Context context, String url, long[] length) throws IOException {
        try {
            return follow(context, new URL(url), length, MAX_REDIRECTS);
        } catch (SSLException refused) {
            return follow(context, new URL(url.replaceFirst("^https:", "http:")), length, MAX_REDIRECTS);
        }
    }

    private static InputStream follow(Context context, URL url, long[] length, int hopsLeft) throws IOException {
        HttpURLConnection conn = connect(context, url);
        String next = Redirects.target(conn.getResponseCode(), conn.getHeaderField("Location"));
        return next == null ? body(conn, length) : hop(context, conn, new URL(url, next), length, hopsLeft);
    }

    private static InputStream hop(Context context, HttpURLConnection from, URL to, long[] length, int hopsLeft)
            throws IOException {
        from.disconnect();
        if (hopsLeft == 0) throw new IOException("Trop de redirections : " + to);
        return follow(context, to, length, hopsLeft - 1);
    }

    private static InputStream body(HttpURLConnection conn, long[] length) throws IOException {
        if (conn.getResponseCode() >= 400) throw new IOException("Erreur " + conn.getResponseCode());
        length[0] = conn.getContentLength();
        return conn.getInputStream();
    }

    private static HttpURLConnection connect(Context context, URL url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("User-Agent", "Onde/1.0 (Android)");
        if (conn instanceof HttpsURLConnection) ((HttpsURLConnection) conn).setSSLSocketFactory(tls(context));
        return conn;
    }

    private static synchronized SSLSocketFactory tls(Context context) throws IOException {
        if (tls == null) tls = buildTls(context);
        return tls;
    }

    private static SSLSocketFactory buildTls(Context context) throws IOException {
        try {
            SSLContext ssl = SSLContext.getInstance("TLS", Conscrypt.newProvider());
            ssl.init(null, new TrustManager[] {new SystemOrBundled(systemTrust(null), systemTrust(bundledRoots(context)))},
                    null);
            return ssl.getSocketFactory();
        } catch (GeneralSecurityException e) {
            throw new IOException("TLS indisponible : " + e.getMessage(), e);
        }
    }

    /** The bundled Mozilla root certificates (res/raw/ca_roots.pem), newer than the phone's 2014 list. */
    private static KeyStore bundledRoots(Context context) throws IOException, GeneralSecurityException {
        try (InputStream pem = context.getResources().openRawResource(R.raw.ca_roots)) {
            KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
            store.load(null, null);
            int i = 0;
            for (Certificate root : CertificateFactory.getInstance("X.509").generateCertificates(pem)) {
                store.setCertificateEntry("root-" + i++, root);
            }
            return store;
        }
    }

    /** The trust manager for {@code store}; null means the system's own certificates. */
    private static X509TrustManager systemTrust(KeyStore store) throws GeneralSecurityException {
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(store);
        return (X509TrustManager) factory.getTrustManagers()[0];
    }

    /** Trusts what the system trusts, and also chains that end at one of the bundled Mozilla roots. */
    private static final class SystemOrBundled implements X509TrustManager {
        private final X509TrustManager system;
        private final X509TrustManager bundled;

        SystemOrBundled(X509TrustManager system, X509TrustManager bundled) {
            this.system = system;
            this.bundled = bundled;
        }

        @Override public void checkServerTrusted(X509Certificate[] chain, String auth) throws CertificateException {
            try {
                system.checkServerTrusted(chain, auth);
            } catch (CertificateException unknownToSystem) {
                bundled.checkServerTrusted(chain, auth);
            }
        }

        @Override public void checkClientTrusted(X509Certificate[] chain, String auth) throws CertificateException {
            system.checkClientTrusted(chain, auth);
        }

        @Override public X509Certificate[] getAcceptedIssuers() {
            return system.getAcceptedIssuers();
        }
    }
}
