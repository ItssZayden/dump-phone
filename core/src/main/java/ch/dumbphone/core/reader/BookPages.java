package ch.dumbphone.core.reader;

/**
 * Pages of the whole book. Only one chapter is laid out at a time: each chapter laid out keeps its real pages, and
 * the others are guessed from their text, at as many pages per letter as the chapters laid out had. Book pages
 * count from 1.
 */
public final class BookPages {
    private final long[] letters;
    private final int[] known;
    private final double perLetter;

    private BookPages(long[] letters, int[] known, double perLetter) {
        this.letters = letters;
        this.known = known;
        this.perLetter = perLetter;
    }

    /** {@code known[i]}: the pages of chapter i once laid out, else 0. */
    public static BookPages of(long[] letters, int[] known) {
        long pages = 0, text = 0;
        for (int i = 0; i < known.length; i++) {
            pages += known[i];
            text += known[i] > 0 ? letters[i] : 0;
        }
        return new BookPages(letters, known, text > 0 ? pages / (double) text : 0);
    }

    public int pages(int chapter) {
        return known[chapter] > 0 ? known[chapter] : (int) Math.round(letters[chapter] * perLetter);
    }

    public int total() {
        return before(letters.length);
    }

    /** The book page of page {@code page} (from 0) of {@code chapter}. */
    public int number(int chapter, int page) {
        return before(chapter) + page + 1;
    }

    private int before(int chapter) {
        int pages = 0;
        for (int i = 0; i < chapter; i++) pages += pages(i);
        return pages;
    }

    /** Where book page {@code page} is; past the last page, the end of the book. */
    public BookPosition at(int page) {
        int left = Math.max(0, page - 1);
        for (int i = 0; i < letters.length; i++) {
            if (left < pages(i)) return new BookPosition(i, Pages.fraction(left, pages(i)));
            left -= pages(i);
        }
        return new BookPosition(letters.length - 1, 1.0);
    }
}
