package ch.dumbphone.core.reader;

import ch.dumbphone.core.Choices;

/** How a manga series is read; chosen per series. */
public enum MangaMode {
    PAGES("Pages, de droite à gauche"), SCROLL("Défilement vertical");

    public final String label;

    MangaMode(String label) {
        this.label = label;
    }

    public MangaMode other() {
        return this == PAGES ? SCROLL : PAGES;
    }

    public static MangaMode decode(String stored) {
        return Choices.decode(MangaMode.class, stored, PAGES);
    }
}
