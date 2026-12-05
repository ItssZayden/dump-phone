package ch.dumbphone.core.reader;

/**
 * « Aller à » : a page of the book typed ("120"), a share of it typed ("42 %"), or, with nothing typed, the share the
 * slider shows. Shares are weighed by the chapters' sizes, as the share shown under the page; pages follow
 * {@link BookPages}, as the page shown under it.
 */
public final class GoTo {
    private GoTo() {}

    /** Where to go; null when the text is no place. */
    public static BookPosition where(String typed, double slid, long[] sizes, BookPages book) {
        String text = String.valueOf(typed).trim();
        if (text.isEmpty()) return BookPosition.locate(sizes, slid);
        boolean share = text.endsWith("%");
        Integer number = numberOrNull(share ? text.substring(0, text.length() - 1).trim() : text);
        if (number == null) return null;
        return share ? BookPosition.locate(sizes, Math.max(0, Math.min(1, number / 100.0))) : book.at(number);
    }

    /** A whole number, maybe negative, of up to nine digits; else null. */
    private static Integer numberOrNull(String text) {
        return text.matches("-?[0-9]{1,9}") ? Integer.valueOf(text) : null;
    }
}
