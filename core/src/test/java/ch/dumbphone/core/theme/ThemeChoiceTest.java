package ch.dumbphone.core.theme;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ThemeChoiceTest {
    @Test public void defaultIsDarkWithRed() {
        assertEquals(new ThemeChoice(Base.SOMBRE, Accent.ROUGE), ThemeChoice.DEFAULT);
    }

    @Test public void choiceRoundTripsThroughItsStoredText() {
        ThemeChoice choice = new ThemeChoice(Base.CREME, Accent.BLEU);
        assertEquals(choice, ThemeChoice.decode(choice.encode()));
    }

    @Test public void unreadableTextFallsBackToTheDefault() {
        assertEquals(ThemeChoice.DEFAULT, ThemeChoice.decode(null));
        assertEquals(ThemeChoice.DEFAULT, ThemeChoice.decode(""));
        assertEquals(ThemeChoice.DEFAULT, ThemeChoice.decode("NUIT ROSE"));
    }

    @Test public void anUnknownAccentKeepsTheKnownBase() {
        assertEquals(new ThemeChoice(Base.LISEUSE, Accent.ROUGE), ThemeChoice.decode("LISEUSE TURQUOISE"));
    }

    @Test public void darkThemeIsDarkAndPaperThemesAreLight() {
        assertTrue(Base.SOMBRE.dark);
        assertFalse(Base.LISEUSE.dark);
        assertFalse(Base.CREME.dark);
    }

    @Test public void inkAccentTakesTheTextColourOfEachBase() {
        assertEquals(Base.SOMBRE.label, Accent.ENCRE.color(Base.SOMBRE));
        assertEquals(Base.CREME.label, Accent.ENCRE.color(Base.CREME));
        assertEquals(0xFFFF3B30, Accent.ROUGE.color(Base.LISEUSE));
    }

    @Test public void choicesDifferWhenEitherPartDiffers() {
        assertFalse(new ThemeChoice(Base.SOMBRE, Accent.ROUGE).equals(new ThemeChoice(Base.SOMBRE, Accent.VERT)));
        assertFalse(new ThemeChoice(Base.SOMBRE, Accent.ROUGE).equals(new ThemeChoice(Base.CREME, Accent.ROUGE)));
        assertFalse(ThemeChoice.DEFAULT.equals("SOMBRE ROUGE"));
        assertEquals(ThemeChoice.DEFAULT.hashCode(), new ThemeChoice(Base.SOMBRE, Accent.ROUGE).hashCode());
    }
}
