package ch.dumbphone.core.reader;

/** A chapter and a page in a manga series; turning pages runs on into the next chapter. */
public final class MangaPosition {
    /** The last page of a chapter whose page count is not known yet. */
    public static final int LAST = -1;

    public final int chapter;
    public final int page;

    public MangaPosition(int chapter, int page) {
        this.chapter = chapter;
        this.page = page;
    }

    /** Null after the last page of the last chapter. */
    public MangaPosition next(int pagesInChapter, int chapters) {
        if (page + 1 < pagesInChapter) return new MangaPosition(chapter, page + 1);
        return chapter + 1 < chapters ? new MangaPosition(chapter + 1, 0) : null;
    }

    /** Null before the first page; the chapter before ends on {@link #LAST}. */
    public MangaPosition previous() {
        if (page > 0) return new MangaPosition(chapter, page - 1);
        return chapter > 0 ? new MangaPosition(chapter - 1, LAST) : null;
    }

    /** The page index once the chapter's page count is known. */
    public int pageIn(int pages) {
        return page == LAST ? pages - 1 : Math.min(page, pages - 1);
    }

    /** Share of the series read, each chapter weighing the same, the page shown counting as read. */
    public double progress(int pagesInChapter, int chapters) {
        if (chapters == 0 || pagesInChapter == 0) return 0;
        return (chapter + (page + 1) / (double) pagesInChapter) / chapters;
    }

    public String encode() {
        return chapter + ":" + page;
    }

    public static MangaPosition decode(String stored) {
        BookPosition read = BookPosition.decode(stored);
        return new MangaPosition(read.chapter, (int) read.fraction);
    }

    /**
     * Where to start again. An EPUB of scans read before as a book kept "chapter:fraction": each of its chapters
     * holds one page, so the chapter is the page.
     */
    public static MangaPosition resume(String stored) {
        MangaPosition read = decode(stored);
        return String.valueOf(stored).contains(".") ? new MangaPosition(0, read.chapter) : read;
    }

    /** The line under a series on the shelf. */
    public static String status(String stored, int chapters) {
        if (chapters == 0) return "Vide";
        if (stored == null) return "Pas commencé · " + chapters + " chapitres";
        return "Chapitre " + (decode(stored).chapter + 1) + " sur " + chapters;
    }
}
