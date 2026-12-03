package ch.dumbphone.core.podcast;

/** Podcast hosts redirect a lot, often between http and https, which Android does not follow on its own. */
public final class Redirects {
    private Redirects() {}

    /** Where to go next, or null when the answer is not a redirect that can be followed. */
    public static String target(int code, String location) {
        boolean redirect = code >= 300 && code < 400;
        return redirect ? location : null;
    }
}
