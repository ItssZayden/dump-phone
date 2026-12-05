package ch.dumbphone.core.reader;

import java.util.List;

/**
 * A book's highlights and notes as a Markdown text, to be read outside the reader: the title, the author, then
 * under each chapter's name its passages as quotes, each followed by its note.
 */
public final class HighlightsExport {
    /** Names a chapter by its number in the book, from 0. */
    public interface Chapters {
        String name(int chapter);
    }

    private HighlightsExport() {}

    /** {@code list} is in reading order, as {@link Highlights} keeps it. */
    public static String markdown(String title, String author, List<Highlight> list, Chapters chapters) {
        StringBuilder text = new StringBuilder("# " + title + "\n");
        if (!author.trim().isEmpty()) text.append('\n').append(author.trim()).append('\n');
        int chapter = -1;
        for (Highlight h : list) {
            if (h.chapter != chapter) text.append("\n## ").append(chapters.name(h.chapter)).append('\n');
            chapter = h.chapter;
            text.append(passage(h));
        }
        return text.toString();
    }

    /** The words as one quoted line, then the note as its own paragraph when there is one. */
    private static String passage(Highlight h) {
        String quote = "\n> " + h.text.replaceAll("\\s+", " ").trim() + "\n";
        return h.note.trim().isEmpty() ? quote : quote + "\n" + h.note.trim() + "\n";
    }

    /** "Walden.md" for "Walden.epub": the book file's name with its ending replaced. */
    public static String fileName(String bookFile) {
        int dot = bookFile.lastIndexOf('.');
        return (dot < 0 ? bookFile : bookFile.substring(0, dot)) + ".md";
    }
}
