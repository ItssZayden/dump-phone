package ch.dumbphone.core.menu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ch.dumbphone.core.launcher.Swipe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class TouchMenuTest {
    private final List<String> done = new ArrayList<>();
    private boolean night;

    private Runnable record(String what) {
        return () -> done.add(what);
    }

    private static List<MenuItem> numbered(int count) {
        List<MenuItem> items = new ArrayList<>();
        for (int i = 1; i <= count; i++) items.add(MenuItem.of("Entrée " + i, () -> { }));
        return items;
    }

    private TouchMenu menu(int perPage, int remembered) {
        List<MenuItem> first = Arrays.asList(
                MenuItem.of("Table des matières", record("toc")),
                MenuItem.of("Signets", record("marks")).separator(),
                MenuItem.sub("Police", () -> Arrays.asList(
                        MenuItem.of("Noto Serif", record("noto")).radio(() -> true),
                        MenuItem.of("Inter", record("inter")).radio(() -> false))),
                MenuItem.of("Mode nuit", () -> night = !night).checked(() -> night),
                MenuItem.of("Retour", record("back")).enabled(() -> false).help("Aucun saut à défaire"),
                MenuItem.of("Garder", record("kept")).keepOpen(),
                MenuItem.of("Minuteur", record("timer")).hold(record("stop")),
                MenuItem.sub("Vide", ArrayList::new));
        return new TouchMenu(Arrays.asList(
                TouchMenu.Tab.of("appbar.navigation", () -> first),
                TouchMenu.Tab.of("appbar.typeset", () -> numbered(23)),
                TouchMenu.Tab.action("appbar.filebrowser", record("library"))), perPage, remembered);
    }

    @Test public void exactlyAPageOfEntriesOrNoneIsOnePageWithNoPageNumbers() {
        TouchMenu m = new TouchMenu(Arrays.asList(TouchMenu.Tab.of("a", () -> numbered(10)),
                TouchMenu.Tab.of("b", ArrayList::new)), 10, 0);
        m.show(0);
        assertEquals(1, m.pages());
        m.show(1);
        assertEquals(1, m.pages());
        assertEquals("", m.pageInfo());
    }

    private static String labels(List<MenuItem> items) {
        StringBuilder out = new StringBuilder();
        for (MenuItem item : items) out.append(item.label()).append('|');
        return out.toString();
    }

    @Test public void aTabShowsItsItemsASubMenuEndsWithATriangle() {
        TouchMenu m = menu(10, 0);
        m.show(0);
        assertEquals(0, m.tab());
        assertEquals(8, m.items().size());
        assertEquals("Table des matières", m.items().get(0).label());
        assertEquals("Police ▸", m.items().get(2).label());
        assertTrue(m.items().get(1).separated());
        assertFalse(m.items().get(0).separated());
        assertEquals("", m.pageInfo());
        assertEquals(1, m.pages());
    }

    @Test public void marksLikeKoreader() {
        TouchMenu m = menu(10, 0);
        m.show(0);
        assertEquals(MenuItem.Mark.NONE, m.items().get(0).mark());
        assertEquals(MenuItem.Mark.BOX_OFF, m.items().get(3).mark());
        night = true;
        assertEquals(MenuItem.Mark.BOX_ON, m.items().get(3).mark());
        m.tap(2);
        assertEquals(MenuItem.Mark.RADIO_ON, m.items().get(0).mark());
        assertEquals(MenuItem.Mark.RADIO_OFF, m.items().get(1).mark());
        assertTrue(m.items().get(0).enabled());
    }

    @Test public void aPlainItemRunsAndClosesACheckOrKeptItemRunsAndStays() {
        TouchMenu m = menu(10, 0);
        m.show(0);
        assertEquals(TouchMenu.After.CLOSE, m.tap(0));
        assertEquals(TouchMenu.After.STAY, m.tap(3));
        assertTrue(night);
        assertEquals(TouchMenu.After.STAY, m.tap(5));
        assertEquals(Arrays.asList("toc", "kept"), done);
    }

    @Test public void aDisabledItemDoesNothingButItsHelpShowsOnHold() {
        TouchMenu m = menu(10, 0);
        m.show(0);
        assertFalse(m.items().get(4).enabled());
        assertEquals(TouchMenu.After.STAY, m.tap(4));
        assertTrue(done.isEmpty());
        assertEquals("Aucun saut à défaire", m.hold(4));
        assertNull(m.hold(0));
        assertNull(m.hold(6));
        assertEquals(Arrays.asList("stop"), done);
    }

    @Test public void aSubMenuOpensUpComesBackAndAtTheTopUpCloses() {
        TouchMenu m = menu(10, 0);
        m.show(0);
        assertEquals(TouchMenu.After.STAY, m.tap(2));
        assertEquals(1, m.depth());
        assertEquals("Noto Serif|Inter|", labels(m.items()));
        assertEquals(TouchMenu.After.STAY, m.tap(1)); // a radio mark keeps the menu open, as in KOReader
        assertEquals(Arrays.asList("inter"), done);
        assertEquals(TouchMenu.After.STAY, m.up());
        assertEquals(0, m.depth());
        assertEquals(8, m.items().size());
        assertEquals(TouchMenu.After.CLOSE, m.up());
    }

    @Test public void anEmptySubMenuDoesNotOpen() {
        TouchMenu m = menu(10, 0);
        m.show(0);
        assertEquals(TouchMenu.After.STAY, m.tap(7));
        assertEquals(0, m.depth());
    }

    @Test public void longMenusAreCutInPagesThatTurnInALoopBySwipes() {
        TouchMenu m = menu(10, 0);
        m.show(1);
        assertEquals(3, m.pages());
        assertEquals("Page 1 de 3", m.pageInfo());
        assertEquals(10, m.items().size());
        assertFalse(m.hasPrevious());
        assertTrue(m.hasNext());
        m.swipe(Swipe.LEFT);
        assertEquals("Entrée 11", m.items().get(0).label());
        m.lastPage();
        assertEquals(3, m.items().size());
        assertFalse(m.hasNext());
        m.nextPage();
        assertEquals(1, m.page());
        m.swipe(Swipe.RIGHT);
        assertEquals(3, m.page());
        m.firstPage();
        m.previousPage();
        assertEquals(3, m.page());
    }

    @Test public void tappingAnItemOnALaterPageCountsFromThatPage() {
        TouchMenu m = menu(10, 0);
        m.show(1);
        m.nextPage();
        assertEquals("Entrée 12", m.items().get(1).label());
    }

    @Test public void fewerItemsFitAPageWhenTheScreenIsShortButNeverMoreThanTenNorLessThanOne() {
        TouchMenu short_ = menu(4, 0);
        short_.show(1);
        assertEquals(6, short_.pages());
        TouchMenu tall = menu(40, 0);
        tall.show(1);
        assertEquals(10, tall.items().size());
        TouchMenu tiny = menu(0, 0);
        tiny.show(1);
        assertEquals(1, tiny.items().size());
    }

    @Test public void comingUpReturnsToThePageOfTheParent() {
        List<MenuItem> deep = numbered(12);
        deep.add(MenuItem.sub("Plus", () -> numbered(2)));
        TouchMenu m = new TouchMenu(Arrays.asList(TouchMenu.Tab.of("x", () -> deep)), 10, 0);
        m.show(0);
        m.nextPage();
        m.tap(2);
        assertEquals(1, m.page());
        m.up();
        assertEquals(2, m.page());
    }

    @Test public void swipeUpClosesSwipeDownComesUpButNeverCloses() {
        TouchMenu m = menu(10, 0);
        m.show(0);
        assertEquals(TouchMenu.After.CLOSE, m.swipe(Swipe.UP));
        m.tap(2);
        assertEquals(TouchMenu.After.STAY, m.swipe(Swipe.DOWN));
        assertEquals(0, m.depth());
        assertEquals(TouchMenu.After.STAY, m.swipe(Swipe.DOWN));
        assertEquals(TouchMenu.After.STAY, m.swipe(Swipe.NONE));
    }

    @Test public void theTabTappedIsRememberedTheTappedAgainGoesBackToItsTop() {
        TouchMenu m = menu(10, 1);
        assertEquals(1, m.remembered());
        m.show(m.remembered());
        assertEquals(TouchMenu.After.STAY, m.tapTab(0));
        assertEquals(0, m.remembered());
        m.tap(2);
        m.tapTab(0);
        assertEquals(0, m.depth());
        assertEquals(3, m.tabCount());
        assertEquals("appbar.typeset", m.icon(1));
    }

    @Test public void anActionTabRunsClosesAndIsNotRemembered() {
        TouchMenu m = menu(10, 1);
        m.show(1);
        assertEquals(TouchMenu.After.CLOSE, m.tapTab(2));
        assertEquals(Arrays.asList("library"), done);
        assertEquals(1, m.remembered());
        assertEquals(1, m.tab());
    }

    @Test public void aTextThatChangesIsReadEachTime() {
        int[] n = {0};
        MenuItem item = MenuItem.of(() -> "Minuteur (" + n[0] + ")", () -> { });
        assertEquals("Minuteur (0)", item.label());
        n[0] = 5;
        assertEquals("Minuteur (5)", item.label());
        assertEquals("Plus ▸", MenuItem.sub(() -> "Plus", ArrayList::new).label());
    }

    @Test public void theTextComesWithoutTheArrowAndTheEntrySaysIfItOpensASubMenu() {
        MenuItem sub = MenuItem.sub("Plus", ArrayList::new);
        assertEquals("Plus", sub.text());
        assertTrue(sub.opensSub());
        MenuItem plain = MenuItem.of("Quitter", () -> { });
        assertEquals("Quitter", plain.text());
        assertFalse(plain.opensSub());
    }

    @Test public void eachMarkHasKoreadersGlyphAndSaysIfItIsOnAndRound() {
        assertEquals("", MenuItem.Mark.NONE.glyph);
        assertEquals("▢", MenuItem.Mark.BOX_OFF.glyph);
        assertEquals("▢", MenuItem.Mark.BOX_ON.glyph);
        assertEquals("◯", MenuItem.Mark.RADIO_OFF.glyph);
        assertEquals("◉", MenuItem.Mark.RADIO_ON.glyph);
        assertTrue(MenuItem.Mark.BOX_ON.on);
        assertFalse(MenuItem.Mark.BOX_OFF.on);
        assertTrue(MenuItem.Mark.RADIO_ON.on);
        assertFalse(MenuItem.Mark.RADIO_OFF.on);
        assertTrue(MenuItem.Mark.RADIO_OFF.round);
        assertFalse(MenuItem.Mark.BOX_ON.round);
        assertFalse(MenuItem.Mark.NONE.on);
    }

    @Test public void aLongPressOnATextCutShortShowsItWholeWhenThereIsNoHelp() {
        TouchMenu m = menu(10, 0);
        m.show(0);
        assertEquals("Table des matières", m.hold(0, true));
        assertNull(m.hold(0, false));
        assertEquals("Aucun saut à défaire", m.hold(4, true));
        assertEquals("Police ▸", m.hold(2, true));
    }
}
