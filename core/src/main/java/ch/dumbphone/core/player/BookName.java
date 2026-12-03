package ch.dumbphone.core.player;

/** Author and title read from a folder named "Author - Title". */
public final class BookName {
    private static final String DASH = " - ";

    public final String author;
    public final String title;

    private BookName(String author, String title) {
        this.author = author;
        this.title = title;
    }

    public static BookName parse(String folder) {
        String[] parts = folder.trim().split(DASH, 2);
        if (parts.length == 1) return new BookName("", parts[0]);
        return new BookName(parts[0].trim(), parts[1].trim());
    }
}
