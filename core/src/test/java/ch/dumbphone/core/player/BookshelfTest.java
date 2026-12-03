package ch.dumbphone.core.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class BookshelfTest {
    private static final Audiobook A = Audiobook.of("A", Collections.<Chapter>emptyList());
    private static final Audiobook B = Audiobook.of("B", Collections.<Chapter>emptyList());
    private static final Audiobook C = Audiobook.of("C", Collections.<Chapter>emptyList());

    @Test public void lastPlayedBookIsCurrentAndLeftOutOfTheOthers() {
        Bookshelf shelf = Bookshelf.of(Arrays.asList(A, B, C), "B");
        assertEquals(B, shelf.current);
        assertEquals(Arrays.asList(A, C), shelf.others);
    }

    @Test public void noCurrentBookWhenNothingWasPlayedOrItIsGone() {
        assertNull(Bookshelf.of(Arrays.asList(A, B), null).current);
        Bookshelf gone = Bookshelf.of(Arrays.asList(A, B), "Z");
        assertNull(gone.current);
        assertEquals(Arrays.asList(A, B), gone.others);
    }
}
