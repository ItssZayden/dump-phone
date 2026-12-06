package ch.dumbphone.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ch.dumbphone.core.journal.Book;
import ch.dumbphone.core.journal.JournalSummary;
import ch.dumbphone.core.journal.PageRead;
import ch.dumbphone.core.journal.ReadingGoal;
import ch.dumbphone.core.journal.ReadingJournal;
import ch.dumbphone.core.launcher.AppEntry;
import ch.dumbphone.core.launcher.FirstRun;
import ch.dumbphone.core.player.Audiobook;
import ch.dumbphone.core.player.Chapter;
import ch.dumbphone.core.player.CoverSampling;
import ch.dumbphone.core.player.AudioTracks;
import ch.dumbphone.core.player.Listened;
import ch.dumbphone.core.player.Position;
import ch.dumbphone.core.player.Speed;
import ch.dumbphone.core.podcast.Nightly;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.TimeZone;
import org.junit.Test;

public class NewRulesTest {
    private static final long DAY = 86_400_000L;

    // --- journal: what counts as a book read

    @Test public void theKoreaderGuideAndGlimpsesAreNotBooks() {
        Book guide = new Book(1, "KOReader Quickstart Guide", "N/A", 7);
        Book glimpse = new Book(2, "Feuilleté", "X", 100);
        Book read = new Book(3, "Walden", "Thoreau", 100);
        JournalSummary s = ReadingJournal.summarize(Arrays.asList(guide, glimpse, read), Arrays.asList(
                new PageRead(1, 1, 0, 300), new PageRead(2, 1, 0, 59), new PageRead(3, 1, 0, 60)), 0, 0);
        assertEquals(1, s.books.size());
        assertEquals("Walden", s.books.get(0).book.title);
        assertEquals(419, s.todaySeconds);
    }

    // --- reading goal

    @Test public void goalProgressIsAShareCappedAtOne() {
        assertEquals(0.5, ReadingGoal.fraction(600, 20), 1e-9);
        assertEquals(1.0, ReadingGoal.fraction(3600, 20), 1e-9);
    }

    @Test public void goalLabelShowsMinutesOutOfTheGoal() {
        assertEquals("12 / 20 min", ReadingGoal.label(12 * 60 + 30, 20));
        assertEquals("Objectif atteint", ReadingGoal.label(20 * 60, 20));
    }

    @Test public void goalChoicesAndDefault() {
        assertEquals(20, ReadingGoal.decode(null));
        assertEquals(45, ReadingGoal.decode("45"));
        assertEquals(20, ReadingGoal.decode("7"));
        assertEquals(5, ReadingGoal.CHOICES.length);
    }

    // --- listened episodes

    private static final Audiobook EPISODE = Audiobook.of("Ep", Collections.singletonList(new Chapter("e.mp3", "", 600_000)));

    @Test public void anEpisodeIsListenedInItsLastHalfMinute() {
        assertTrue(Listened.isFinished(EPISODE, new Position(0, 570_000)));
        assertFalse(Listened.isFinished(EPISODE, new Position(0, 569_999)));
    }

    @Test public void listenedEpisodesGoAfterSevenDays() {
        assertFalse(Listened.shouldDelete(7, 1, 7 * DAY + 1));
        assertTrue(Listened.shouldDelete(7, 1, 7 * DAY + 2));
    }

    @Test public void theListenedMarkIsSetOnceAtTheEnd() {
        Position end = new Position(0, 590_000);
        assertTrue(Listened.isNewlyFinished(EPISODE, end, 0));
        assertFalse(Listened.isNewlyFinished(EPISODE, end, 123));
        assertFalse(Listened.isNewlyFinished(EPISODE, new Position(0, 1_000), 0));
        Audiobook songs = Audiobook.music("Titres", "", Collections.singletonList(new Chapter("s.mp3", "", 600_000)));
        assertFalse(Listened.isNewlyFinished(songs, end, 0));
    }

    @Test public void coversAreHalvedWhileTheyStayAtLeastAsLargeAsShown() {
        assertEquals(1, CoverSampling.factor(600, 600, 500));
        assertEquals(2, CoverSampling.factor(1400, 1000, 500));
        assertEquals(4, CoverSampling.factor(3000, 2000, 500));
        assertEquals(1, CoverSampling.factor(0, 0, 500));
    }

    @Test public void theFirstAudioTrackOfAFileIsPlayed() {
        assertEquals(1, AudioTracks.first(java.util.Arrays.asList("video/avc", "audio/mpeg", "audio/mp4a-latm")));
        assertEquals(-1, AudioTracks.first(java.util.Arrays.asList("video/avc", "text/plain")));
    }

    @Test public void listenedEpisodesSaySo() {
        assertEquals("  ·  Écouté", Listened.mark(5));
        assertEquals("", Listened.mark(0));
    }

    @Test public void onlyEpisodesListenedLongAgoAreDeletedAndOnlyWhenAsked() {
        assertTrue(Listened.shouldDelete(7, 1, 8 * DAY));
        assertFalse(Listened.shouldDelete(Listened.NEVER, 1, 8 * DAY));
        assertFalse(Listened.shouldDelete(7, 0, 8 * DAY));
        assertFalse(Listened.shouldDelete(7, 1, 2 * DAY));
    }

    @Test public void anEpisodeAndItsPositionShareOneKey() {
        assertEquals("podcast:CQFD/ep.mp3", ch.dumbphone.core.player.Episode.key("CQFD", "ep.mp3"));
    }

    // --- speed

    @Test public void speedsCycleAndWrap() {
        assertEquals(Speed.X1_25, Speed.X1.next());
        assertEquals(Speed.X0_75, Speed.X2.next());
    }

    @Test public void speedReadsInFrench() {
        assertEquals("1,25×", Speed.X1_25.label);
        assertEquals("1×", Speed.X1.label);
        assertEquals(1.5f, Speed.X1_5.factor, 1e-6);
    }

    @Test public void unknownSpeedIsNormal() {
        assertEquals(Speed.X1, Speed.decode("X9"));
        assertEquals(Speed.X1_5, Speed.decode("X1_5"));
    }

    // --- apps Onde and the home screen replace

    @Test public void replacedAppsAreHiddenOnce() {
        AppEntry antenna = new AppEntry("AntennaPod", "de.danoeh.antennapod", "Main");
        AppEntry vinyl = new AppEntry("Vinyl", "com.poupa.vinylmusicplayer", "Main");
        AppEntry kiss = new AppEntry("KISS", "fr.neamar.kiss", "Main");
        AppEntry koreader = new AppEntry("KOReader", "org.koreader.launcher", "Main");
        assertEquals(new HashSet<>(Arrays.asList(antenna.key(), vinyl.key(), kiss.key())),
                FirstRun.replaced(Arrays.asList(antenna, vinyl, kiss, koreader)));
    }

    // --- nightly refresh

    @Test public void nextRefreshIsAtThreeInTheMorning() {
        TimeZone zurich = TimeZone.getTimeZone("Europe/Zurich");
        long evening = 1_796_230_800_000L; // 2026-12-02 18:00 in Zurich
        assertEquals(1_796_263_200_000L, Nightly.nextRun(evening, zurich)); // 2026-12-03 03:00
    }

    @Test public void justBeforeThreeItIsTheSameNight() {
        TimeZone zurich = TimeZone.getTimeZone("Europe/Zurich");
        long twoAm = 1_796_259_600_000L; // 2026-12-03 02:00
        assertEquals(1_796_263_200_000L, Nightly.nextRun(twoAm, zurich));
    }

    @Test public void atThreeExactlyTheNextRunIsTomorrow() {
        TimeZone zurich = TimeZone.getTimeZone("Europe/Zurich");
        assertEquals(1_796_263_200_000L + DAY, Nightly.nextRun(1_796_263_200_000L, zurich));
    }

    @Test public void moreRulesPinnedAtTheirEdges() {
        assertEquals(0, AudioTracks.first(Arrays.asList("audio/mpeg")));
        assertEquals("  ·  Écouté", Listened.mark(1));
        long heard = 1_796_000_000_000L;
        assertFalse(Listened.shouldDelete(7, heard, heard + DAY));
    }
}
