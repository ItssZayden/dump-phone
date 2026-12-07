package ch.dumbphone.core.reader;

/**
 * How manga pages are shown, the same for every series: white margins cropped, colours turned around for the
 * night, blank pages skipped, the zoom kept from one page to the next. All off at first.
 */
public final class MangaLook {
    private static final String[] NAMES = {"Recadrer les marges", "Mode nuit", "Sauter les pages blanches",
            "Garder le zoom"};

    public final boolean crop;
    public final boolean night;
    public final boolean skipBlank;
    public final boolean keepZoom;
    private final boolean[] on;

    private MangaLook(boolean[] on) {
        this.on = on;
        crop = on[0];
        night = on[1];
        skipBlank = on[2];
        keepZoom = on[3];
    }

    /** All off when nothing, or something unknown, was kept. */
    public static MangaLook decode(String kept) {
        String text = String.valueOf(kept);
        boolean[] on = new boolean[NAMES.length];
        boolean known = text.matches("[01]{" + NAMES.length + "}");
        for (int i = 0; i < on.length; i++) on[i] = known && text.charAt(i) == '1';
        return new MangaLook(on);
    }

    public String encode() {
        StringBuilder text = new StringBuilder();
        for (boolean b : on) text.append(b ? '1' : '0');
        return text.toString();
    }

    /** The same look with choice {@code index} turned the other way. */
    public MangaLook toggled(int index) {
        boolean[] next = on.clone();
        next[index] = !next[index];
        return new MangaLook(next);
    }

    /** One line per choice for the menu, "Mode nuit : oui". */
    public String[] labels() {
        String[] labels = new String[NAMES.length];
        for (int i = 0; i < labels.length; i++) labels[i] = NAMES[i] + (on[i] ? " : oui" : " : non");
        return labels;
    }
}
