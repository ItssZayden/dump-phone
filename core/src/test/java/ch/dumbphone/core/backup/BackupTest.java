package ch.dumbphone.core.backup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class BackupTest {
    @Test public void theAppsDataIsKept() {
        assertTrue(Backup.kept(".dumbphone/lecture.log"));
        assertTrue(Backup.kept(".dumbphone/sumiflow-reglages.tsv"));
        assertTrue(Backup.kept("Apprendre/Cartes/Vocabulaire.tsv"));
        assertTrue(Backup.kept("Apprendre/.suivi/progres.tsv"));
        assertTrue(Backup.kept("Podcasts/.abonnements.txt"));
    }

    @Test public void otherFilesAreNot() {
        assertFalse(Backup.kept("Podcasts/Une émission/episode.mp3"));
        assertFalse(Backup.kept("Books/livre.epub"));
        assertFalse(Backup.kept(".dumbphoneX/a"));
        assertFalse(Backup.kept("Apprendre"));
        assertFalse(Backup.kept(""));
    }

    @Test public void halfWrittenFilesAreNot() {
        assertFalse(Backup.kept(".dumbphone/sumiflow-reglages.tsv.nouveau"));
        assertFalse(Backup.kept("Apprendre/Cartes/a.tsv.part"));
        assertFalse(Backup.kept(".dumbphone/onde-reglages.tsv.reprendre"));
    }

    @Test public void aPathLeavingItsFolderIsRefused() {
        assertFalse(Backup.kept("Apprendre/../Books/a.epub"));
        assertFalse(Backup.kept(".dumbphone/.."));
        assertFalse(Backup.kept("/Apprendre/a.tsv"));
        assertFalse(Backup.kept("Apprendre\\..\\a"));
        assertFalse(Backup.kept("Apprendre//a"));
        assertFalse(Backup.kept("Apprendre/a\\..\\..\\b"));
        assertFalse(Backup.kept("Apprendre/a/"));
        assertFalse(Backup.kept("Apprendre/./a"));
    }

    @Test public void anArchiveIsNamedByItsTime() {
        assertEquals("dumbphone-2026-12-06-090507.zip", Backup.name(2026, 12, 6, 9, 5, 7));
        assertEquals("dumbphone-2027-01-31-235959.zip", Backup.name(2027, 1, 31, 23, 59, 59));
    }

    @Test public void archivesAreListedNewestFirst() {
        assertEquals(Arrays.asList("dumbphone-2026-12-06-135000.zip", "dumbphone-2026-12-06-090500.zip",
                "dumbphone-2026-11-30-220000.zip"),
                Backup.archives(Arrays.asList("dumbphone-2026-12-06-090500.zip", "notes.txt", "dumbphone-2026-11-30-220000.zip",
                        "dumbphone-2026-12-06-135000.zip", "dumbphone-2026-12-06-135000.zip.nouveau", "dumbphone-x.zip", "dumbphone-2026-12-06-1350.zip")));
        assertEquals(Collections.emptyList(), Backup.archives(Collections.<String>emptyList()));
    }

    @Test public void onlyTheLastFiveStay() {
        assertEquals(Arrays.asList("dumbphone-2026-12-01-100000.zip"),
                Backup.extra(Arrays.asList("dumbphone-2026-12-02-100000.zip", "dumbphone-2026-12-01-100000.zip",
                        "dumbphone-2026-12-06-100000.zip", "dumbphone-2026-12-05-100000.zip", "dumbphone-2026-12-04-100000.zip",
                        "dumbphone-2026-12-03-100000.zip")));
        assertEquals(Collections.emptyList(), Backup.extra(Arrays.asList("dumbphone-2026-12-02-100000.zip",
                "dumbphone-2026-12-03-100000.zip", "dumbphone-2026-12-04-100000.zip", "dumbphone-2026-12-05-100000.zip",
                "dumbphone-2026-12-06-100000.zip")));
        assertEquals(5, Backup.KEEP);
    }

    @Test public void anArchiveIsShownByItsDate() {
        assertEquals(Arrays.asList("6 déc. 2026 à 13:50", "1 janv. 2027 à 09:05", "31 mai 2027 à 00:00"),
                Backup.labels(Arrays.asList("dumbphone-2026-12-06-135000.zip", "dumbphone-2027-01-01-090500.zip",
                        "dumbphone-2027-05-31-000000.zip")));
        assertEquals(Collections.emptyList(), Backup.labels(Collections.<String>emptyList()));
    }

    @Test public void archivesOfTheSameMinuteShowTheirSeconds() {
        assertEquals(Arrays.asList("6 déc. 2026 à 14:11:20", "6 déc. 2026 à 14:11:05", "6 déc. 2026 à 14:10"),
                Backup.labels(Arrays.asList("dumbphone-2026-12-06-141120.zip", "dumbphone-2026-12-06-141105.zip",
                        "dumbphone-2026-12-06-141033.zip")));
        assertEquals(Arrays.asList("7 déc. 2026 à 14:11", "6 déc. 2026 à 14:11"),
                Backup.labels(Arrays.asList("dumbphone-2026-12-07-141120.zip", "dumbphone-2026-12-06-141105.zip")));
    }

    @Test public void aBackupIsDueOnceADay() {
        assertTrue(Backup.isDue(Collections.<String>emptyList(), "2026-12-06"));
        assertTrue(Backup.isDue(Arrays.asList("dumbphone-2026-12-05-235959.zip", "dumbphone-2026-12-07-000000.zip"),
                "2026-12-06"));
        assertFalse(Backup.isDue(Arrays.asList("dumbphone-2026-12-05-100000.zip", "dumbphone-2026-12-06-000001.zip"),
                "2026-12-06"));
    }

    @Test public void theCountOfFilesIsSaid() {
        assertEquals("Sauvegarde faite : 1 fichier", Backup.saved(1));
        assertEquals("Sauvegarde faite : 12 fichiers", Backup.saved(12));
        assertEquals("Données remises : 0 fichier", Backup.restored(0));
        assertEquals("Données remises : 3 fichiers", Backup.restored(3));
    }

    @Test public void theSettingsCopiesInAnArchiveAreNamed() {
        assertEquals("sumiflow", Backup.settingsCopy(".dumbphone/sumiflow-reglages.tsv"));
        assertEquals(null, Backup.settingsCopy(".dumbphone/lecture.log"));
        assertEquals(null, Backup.settingsCopy("Apprendre/x-reglages.tsv"));
        assertEquals(null, Backup.settingsCopy(".dumbphone/a/b-reglages.tsv"));
    }
}
