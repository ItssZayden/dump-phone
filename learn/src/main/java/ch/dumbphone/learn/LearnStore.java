package ch.dumbphone.learn;

import android.content.Context;
import android.os.Environment;
import ch.dumbphone.core.Days;
import ch.dumbphone.core.journal.JournalSummary;
import ch.dumbphone.core.learn.Card;
import ch.dumbphone.core.learn.DeckFiles;
import ch.dumbphone.core.learn.CardState;
import ch.dumbphone.core.learn.DeckStates;
import ch.dumbphone.core.learn.DeckText;
import ch.dumbphone.core.learn.Grade;
import ch.dumbphone.core.learn.LearnProgress;
import ch.dumbphone.core.learn.Session;
import ch.dumbphone.core.learn.StatsExport;
import ch.dumbphone.core.learn.WeekGoal;
import ch.dumbphone.journal.JournalData;
import ch.dumbphone.ui.Streams;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * Apprendre's files on the SD card. Language courses are text files under Apprendre/Langues. Decks are text
 * files under Apprendre/Cartes, one card per line, which the
 * reader may also write or copy there (.tsv, .csv, .txt). What the cards remember and the game's progress are
 * under Apprendre/.suivi, so they survive a reinstall.
 */
public final class LearnStore {
    /** New cards shown a day in each deck, besides those due. */
    static final int NEW_A_DAY = 10;
    static final int[] GOALS = {10, 20, 30, 50};
    private static final int USUAL_GOAL = 20;

    private LearnStore() {}

    private static File root() {
        return new File(Environment.getExternalStorageDirectory(), "Apprendre");
    }

    static File decksFolder() {
        return new File(Environment.getExternalStorageDirectory(), DeckFiles.FOLDER);
    }

    private static File kept(String name) {
        return new File(root(), ".suivi/" + name);
    }

    static List<File> decks() {
        return DeckFiles.in(decksFolder());
    }

    /** A deck's name as shown: its file name without the ending. */
    static String name(File deck) {
        return DeckFiles.name(deck);
    }

    /**
     * The file of a deck with this name, made empty when there is none yet; tabs, slashes and the like in the
     * name become spaces.
     */
    static File newDeck(String name) {
        File deck = DeckFiles.named(decksFolder(), name);
        if (!deck.exists()) saveCards(deck, new ArrayList<Card>());
        return deck;
    }

    static List<Card> cards(File deck) {
        return DeckText.parse(Streams.text(deck));
    }

    static void saveCards(File deck, List<Card> cards) {
        write(deck, DeckText.format(cards));
    }

    static Map<String, CardState> states(File deck) {
        return DeckStates.parse(Streams.text(kept(deck.getName())));
    }

    static void saveStates(File deck, Map<String, CardState> states) {
        write(kept(deck.getName()), DeckStates.format(states));
    }

    /** The deck's file and what its cards remembered. */
    static void delete(File deck) {
        kept(deck.getName()).delete();
        deck.delete();
    }

    // --- language courses

    /** Courses are files like decks, their sentences in learning order: French, tab, the language learnt. */
    static List<File> courses() {
        return DeckFiles.in(new File(root(), "Langues"));
    }

    /** How many lessons of the course are done. */
    static int lessonsDone(File course) {
        String kept = Streams.text(LearnStore.kept("cours-" + course.getName())).trim();
        return kept.matches("[0-9]{1,6}") ? Integer.parseInt(kept) : 0;
    }

    static void saveLessonsDone(File course, int lessons) {
        write(kept("cours-" + course.getName()), String.valueOf(lessons));
    }

    /** A sentence got wrong in a lesson joins the deck of that language, to be reviewed like any card. */
    static void addMistake(File course, Card phrase) {
        File deck = newDeck("Langues - " + name(course));
        List<Card> cards = cards(deck);
        for (Card card : cards) {
            if (card.front.equals(phrase.front)) return;
        }
        cards.add(phrase);
        saveCards(deck, cards);
    }

    /** The game's progress as kept, for a session: the reading and the missed days were taken in by {@link #game}. */
    static LearnProgress progress() {
        return LearnProgress.parse(Streams.text(kept("progres.tsv")));
    }

    /**
     * The game's progress brought up to date, then kept: first what the reading journal says (the minutes read
     * earn points and may reach a day), then the days missed since last time, covered by freezes when they can be.
     * In this order, so that a day read is never taken as missed. Off the main thread: the journal may be read.
     */
    public static LearnProgress game(Context context) {
        JournalSummary journal = JournalData.summary(context);
        Map<Long, Long> read = journal == null ? Collections.<Long, Long>emptyMap() : journal.secondsPerDay;
        LearnProgress game = progress().read(read, JournalData.goalMinutes(context)).settled(today());
        saveProgress(game);
        return game;
    }

    static void saveProgress(LearnProgress progress) {
        write(kept("progres.tsv"), progress.format());
    }

    /** A right answer, in a lesson or a game, counts for the day like a card known; it is saved at once. */
    static LearnProgress knew(LearnProgress progress) {
        LearnProgress next = progress.answered(today(), Grade.GOOD, goal());
        saveProgress(next);
        return next;
    }

    /** Cards to know a day for the flame to burn. */
    public static int goal() {
        String kept = Streams.text(LearnStore.kept("objectif")).trim();
        return kept.matches("[0-9]{1,3}") ? Integer.parseInt(kept) : USUAL_GOAL;
    }

    static void saveGoal(int cards) {
        write(kept("objectif"), String.valueOf(cards));
    }

    /** Days a week with their goal reached. */
    public static int weekGoal() {
        return WeekGoal.parse(Streams.text(kept("objectif-semaine")));
    }

    static void saveWeekGoal(int days) {
        write(kept("objectif-semaine"), String.valueOf(days));
    }

    /** Cards due today in every deck, new ones left out. Off the main thread: every deck is read. */
    public static int due() {
        int due = 0;
        for (File deck : decks()) due += Session.today(cards(deck), states(deck), today(), 0).size();
        return due;
    }

    public static long today() {
        long now = System.currentTimeMillis();
        return Days.localDay(now / 1000, TimeZone.getDefault().getOffset(now) / 1000);
    }

    /** The statistics as a table, in Apprendre/statistiques.csv; the file's path, to tell the reader. */
    static String exportStats(LearnProgress progress) {
        File file = new File(root(), StatsExport.FILE);
        write(file, StatsExport.csv(progress));
        return "Apprendre/" + file.getName();
    }

    /** A full or missing card loses this change; the screens go on with what they hold. */
    private static void write(File file, String text) {
        file.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes("UTF-8"));
        } catch (IOException ignored) {
            // nothing more can be done here
        }
    }
}
