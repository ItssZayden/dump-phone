package ch.dumbphone.core.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import org.junit.Test;

public class AudiobookTest {
    private static final Chapter ONE = new Chapter("book_01.mp3", "Chapitre 1", 60_000);
    private static final Chapter TWO = new Chapter("book_02.mp3", "Chapitre 2", 120_000);
    private static final Chapter TEN = new Chapter("book_10.mp3", "Chapitre 10", 30_000);
    private static final Audiobook BOOK = Audiobook.of("Candide", Arrays.asList(TEN, ONE, TWO));

    @Test public void folderNameGivesAuthorAndName() {
        Audiobook book = Audiobook.of("Verne - Le Tour du monde", Arrays.asList(ONE));
        assertEquals("Verne", book.author);
        assertEquals("Le Tour du monde", book.name);
        assertEquals("Verne - Le Tour du monde", book.title);
    }

    @Test public void chaptersAreInNaturalFileOrder() {
        assertEquals(Arrays.asList(ONE, TWO, TEN), BOOK.chapters());
    }

    @Test public void totalIsTheSumOfChapters() {
        assertEquals(210_000, BOOK.totalMs());
    }

    @Test public void elapsedAndRemainingCountEarlierChapters() {
        Position p = new Position(1, 30_000);
        assertEquals(90_000, BOOK.elapsedMs(p));
        assertEquals(120_000, BOOK.remainingMs(p));
        assertEquals(90 / 210.0, BOOK.progress(p), 1e-9);
    }

    @Test public void seekForwardWithinChapter() {
        assertEquals(new Position(1, 60_000), BOOK.seek(new Position(1, 30_000), 30_000));
    }

    @Test public void seekForwardCrossesIntoNextChapter() {
        assertEquals(new Position(1, 10_000), BOOK.seek(new Position(0, 50_000), 20_000));
    }

    @Test public void seekBackCrossesIntoPreviousChapter() {
        assertEquals(new Position(0, 55_000), BOOK.seek(new Position(1, 10_000), -15_000));
    }

    @Test public void seekLandingOnABoundaryStartsTheNextChapter() {
        assertEquals(new Position(1, 0), BOOK.seek(new Position(0, 50_000), 10_000));
    }

    @Test public void seekStopsAtTheStartAndTheEnd() {
        assertEquals(new Position(0, 0), BOOK.seek(new Position(0, 5_000), -15_000));
        assertEquals(new Position(2, 30_000), BOOK.seek(new Position(2, 20_000), 60_000));
    }

    @Test public void nextChapterStartsAtZeroAndThereIsNoneAfterTheLast() {
        assertEquals(new Position(2, 0), BOOK.next(new Position(1, 119_000)));
        assertNull(BOOK.next(new Position(2, 0)));
    }

    @Test public void restoreReadsASavedPosition() {
        assertEquals(new Position(1, 42_000), BOOK.restore(new Position(1, 42_000).encode()));
    }

    @Test public void restoreFallsBackToTheStartOnBadInput() {
        assertEquals(Position.START, BOOK.restore(null));
        assertEquals(Position.START, BOOK.restore("nonsense"));
        assertEquals(Position.START, BOOK.restore("x:y"));
    }

    @Test public void restoreKeepsTheStartOfALaterChapter() {
        assertEquals(new Position(1, 0), BOOK.restore("1:0"));
    }

    @Test public void restoreClampsPositionsTheBookNoLongerHas() {
        assertEquals(new Position(2, 30_000), BOOK.restore("9:5"));
        assertEquals(new Position(2, 30_000), BOOK.restore("3:5"));
        assertEquals(new Position(0, 60_000), BOOK.restore("0:999999"));
        assertEquals(Position.START, BOOK.restore("-1:5"));
    }

    @Test public void chapterTitleComesFromTheFile() {
        assertEquals("Chapitre 2", BOOK.chapterTitle(1));
    }

    @Test public void untitledChapterIsNamedByItsNumber() {
        Audiobook book = Audiobook.of("X", Arrays.asList(new Chapter("a_01.mp3", "", 1), new Chapter("a_02.mp3", " ", 1)));
        assertEquals("Chapitre 1", book.chapterTitle(0));
        assertEquals("Chapitre 2", book.chapterTitle(1));
    }

    @Test public void chapterTitlesListEveryChapterInOrder() {
        org.junit.Assert.assertArrayEquals(new String[] {"Chapitre 1", "Chapitre 2", "Chapitre 10"},
                BOOK.chapterTitles());
    }

    @Test public void chapterFractionIsTheShareOfTheCurrentChapter() {
        assertEquals(0.25, BOOK.chapterFraction(new Position(1, 30_000)), 1e-9);
        Audiobook silent = Audiobook.of("S", Arrays.asList(new Chapter("s.mp3", "", 0)));
        assertEquals(0.0, silent.chapterFraction(Position.START), 1e-9);
    }

    @Test public void statusOfABookNamesTheChapterAndTimeLeft() {
        assertEquals("Chapitre 2 sur 3  ·  2 min restantes", BOOK.status(new Position(1, 30_000)));
    }

    @Test public void statusOfASingleFileIsJustTheTimeLeft() {
        Audiobook episode = Audiobook.of("Ep", Arrays.asList(new Chapter("e.mp3", "", 3_600_000)));
        assertEquals("1 h 00 restantes", episode.status(Position.START));
    }

    @Test public void aMusicQueueKeepsItsOrderAndSaysItIsMusic() {
        Audiobook queue = Audiobook.music("Jardin", "Alain", Arrays.asList(TEN, ONE));
        assertEquals(Arrays.asList(TEN, ONE), queue.chapters());
        assertEquals(true, queue.isMusic());
        assertEquals("Jardin", queue.name);
        assertEquals(false, BOOK.isMusic());
    }

    @Test public void statusOfMusicCountsSongs() {
        Audiobook queue = Audiobook.music("Titres", "", Arrays.asList(ONE, TWO));
        assertEquals("Titre 2 sur 2", queue.status(new Position(1, 0)));
    }

    @Test public void anEmptyBookHasNoLength() {
        Audiobook empty = Audiobook.of("Vide", Arrays.<Chapter>asList());
        assertEquals(0, empty.totalMs());
        assertEquals(0.0, empty.progress(Position.START), 1e-9);
    }

    @Test public void eachBookKeepsItsSpeedAndEachShowOneForAllItsEpisodes() {
        assertEquals("Candide", BOOK.speedKey());
        Audiobook first = new Episode("Le Show", "/p/a.mp3", "a.mp3", "A", 1, 0).asAudiobook();
        Audiobook second = new Episode("Le Show", "/p/b.mp3", "b.mp3", "B", 1, 0).asAudiobook();
        assertEquals("podcast:Le Show", first.speedKey());
        assertEquals(first.speedKey(), second.speedKey());
    }
}
