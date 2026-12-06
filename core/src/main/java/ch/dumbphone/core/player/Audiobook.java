package ch.dumbphone.core.player;

import ch.dumbphone.core.Durations;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** A book made of chapter files, and the arithmetic of moving through it. */
public final class Audiobook {
    private static final String MUSIC = "music:";
    private static final String PODCAST = "podcast:";

    /** Stable identity: positions are saved under it. */
    public final String title;
    /** Author of a book, or show of a podcast episode. */
    public final String author;
    /** What the screens show as the title. */
    public final String name;
    private final List<Chapter> chapters;

    private Audiobook(String title, String author, String name, List<Chapter> chapters) {
        this.title = title;
        this.author = author;
        this.name = name;
        this.chapters = Collections.unmodifiableList(chapters);
    }

    /** A book folder named "Author - Title". */
    public static Audiobook of(String folder, List<Chapter> chapters) {
        BookName parsed = BookName.parse(folder);
        return named(folder, parsed.author, parsed.title, chapters);
    }

    /** A play queue of songs, in the order given (album order, or shuffled). */
    public static Audiobook music(String name, String author, List<Chapter> songs) {
        return new Audiobook(MUSIC + name, author, name, new ArrayList<>(songs));
    }

    /** Where the speed is kept: the book's own, or one for all the episodes of a show. */
    public String speedKey() {
        return title.startsWith(PODCAST) ? PODCAST + author : title;
    }

    public boolean isMusic() {
        return title.startsWith(MUSIC);
    }

    public static Audiobook named(String title, String author, String name, List<Chapter> chapters) {
        List<Chapter> sorted = new ArrayList<>(chapters);
        Collections.sort(sorted, new Comparator<Chapter>() {
            @Override public int compare(Chapter a, Chapter b) {
                return NaturalOrder.INSTANCE.compare(a.fileName, b.fileName);
            }
        });
        return new Audiobook(title, author, name, sorted);
    }

    public List<Chapter> chapters() {
        return chapters;
    }

    /** The file's own title, or "Chapitre n" when the file has none. */
    public String chapterTitle(int index) {
        String title = chapters.get(index).title.trim();
        return title.isEmpty() ? "Chapitre " + (index + 1) : title;
    }

    public String[] chapterTitles() {
        String[] titles = new String[chapters.size()];
        for (int i = 0; i < titles.length; i++) titles[i] = chapterTitle(i);
        return titles;
    }

    /** How far into its own chapter a position is, from 0 to 1. */
    public double chapterFraction(Position p) {
        long length = chapters.get(p.chapter).durationMs;
        return length == 0 ? 0.0 : p.offsetMs / (double) length;
    }

    /** The line under the title on the player: chapter and time left, or only time left for one file. */
    public String status(Position p) {
        if (isMusic()) return "Titre " + (p.chapter + 1) + " sur " + chapters.size();
        String left = Durations.human(remainingMs(p) / 1000) + " restantes";
        if (chapters.size() == 1) return left;
        return "Chapitre " + (p.chapter + 1) + " sur " + chapters.size() + "  ·  " + left;
    }

    public long totalMs() {
        return startOf(chapters.size());
    }

    public long elapsedMs(Position p) {
        return startOf(p.chapter) + p.offsetMs;
    }

    public long remainingMs(Position p) {
        return totalMs() - elapsedMs(p);
    }

    public double progress(Position p) {
        long total = totalMs();
        return total == 0 ? 0.0 : elapsedMs(p) / (double) total;
    }

    /** Moves by {@code deltaMs}, across chapters, never past the start or the end. */
    public Position seek(Position from, long deltaMs) {
        return at(elapsedMs(from) + deltaMs);
    }

    /** The start of the following chapter, or null after the last one. */
    public Position next(Position p) {
        return p.chapter + 1 < chapters.size() ? new Position(p.chapter + 1, 0) : null;
    }

    /** Reads a stored position; anything unreadable starts the book over. */
    public Position restore(String stored) {
        if (stored == null) return Position.START;
        String[] parts = stored.split(":");
        if (parts.length != 2) return Position.START;
        try {
            int chapter = Integer.parseInt(parts[0]);
            long offset = Long.parseLong(parts[1]);
            if (chapter < 0 || offset < 0) return Position.START;
            if (chapter >= chapters.size()) return at(totalMs());
            return new Position(chapter, Math.min(offset, chapters.get(chapter).durationMs));
        } catch (NumberFormatException e) {
            return Position.START;
        }
    }

    private Position at(long elapsedMs) {
        if (chapters.isEmpty()) return Position.START;
        long remaining = Math.max(0, Math.min(elapsedMs, totalMs()));
        for (int i = 0; i < chapters.size() - 1; i++) {
            long length = chapters.get(i).durationMs;
            if (remaining < length) return new Position(i, remaining);
            remaining -= length;
        }
        return new Position(chapters.size() - 1, remaining);
    }

    private long startOf(int chapter) {
        long sum = 0;
        for (int i = 0; i < chapter; i++) sum += chapters.get(i).durationMs;
        return sum;
    }
}
