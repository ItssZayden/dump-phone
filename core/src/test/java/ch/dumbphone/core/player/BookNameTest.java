package ch.dumbphone.core.player;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BookNameTest {
    @Test public void authorAndTitleAreSplitOnTheFirstDash() {
        BookName name = BookName.parse("Verne - Le Tour du monde - 80 jours");
        assertEquals("Verne", name.author);
        assertEquals("Le Tour du monde - 80 jours", name.title);
    }

    @Test public void folderWithoutDashIsAllTitle() {
        BookName name = BookName.parse("Candide");
        assertEquals("", name.author);
        assertEquals("Candide", name.title);
    }

    @Test public void surroundingSpacesAreTrimmed() {
        BookName name = BookName.parse("  Platon -  Apologie  ");
        assertEquals("Platon", name.author);
        assertEquals("Apologie", name.title);
    }
}
