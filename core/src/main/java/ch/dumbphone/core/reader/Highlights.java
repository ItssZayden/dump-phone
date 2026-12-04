package ch.dumbphone.core.reader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A book's highlights, in reading order, stored one per line as "position TAB nth TAB text TAB note". */
public final class Highlights {
    private Highlights() {}

    /** A new list with {@code h} in its place; the same passage already there is replaced (a new note). */
    public static List<Highlight> add(List<Highlight> list, Highlight h) {
        List<Highlight> next = new ArrayList<>();
        for (Highlight old : list) addIfOther(next, old, h);
        next.add(h);
        Collections.sort(next, (a, b) -> BookPosition.compare(a.at(), b.at()));
        return next;
    }

    private static void addIfOther(List<Highlight> next, Highlight old, Highlight h) {
        if (!old.samePassage(h)) next.add(old);
    }

    /** {@code list} with the passages of {@code more} it does not have yet; its own notes are kept. */
    public static List<Highlight> addAll(List<Highlight> list, List<Highlight> more) {
        List<Highlight> next = list;
        for (Highlight h : more) next = addIfNew(next, h);
        return next;
    }

    private static List<Highlight> addIfNew(List<Highlight> list, Highlight h) {
        for (Highlight old : list) {
            if (old.samePassage(h)) return list;
        }
        return add(list, h);
    }

    /** Which of its chapter's highlights the one at {@code index} is, counting from 0. */
    public static int rankInChapter(List<Highlight> list, int index) {
        int rank = 0;
        for (int i = 0; i < index; i++) rank += list.get(i).chapter == list.get(index).chapter ? 1 : 0;
        return rank;
    }

    /** A new list without the highlight at {@code index}. */
    public static List<Highlight> remove(List<Highlight> list, int index) {
        List<Highlight> next = new ArrayList<>(list);
        next.remove(index);
        return next;
    }

    /** The highlights of one chapter, in reading order. */
    public static List<Highlight> inChapter(List<Highlight> list, int chapter) {
        List<Highlight> mine = new ArrayList<>();
        for (Highlight h : list) addIfIn(mine, h, chapter);
        return mine;
    }

    private static void addIfIn(List<Highlight> mine, Highlight h, int chapter) {
        if (h.chapter == chapter) mine.add(h);
    }

    /** [{"t": words, "n": nth}, ...]: what the page script needs to paint them. */
    public static String forPage(List<Highlight> list) {
        StringBuilder json = new StringBuilder();
        for (Highlight h : list) json.append(",{\"t\":").append(quote(h.text)).append(",\"n\":").append(h.nth).append('}');
        return "[" + (json.length() == 0 ? "" : json.substring(1)) + "]";
    }

    private static String quote(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) out.append(jsonChar(c));
        return out.append('"').toString();
    }

    private static String jsonChar(char c) {
        if (c == '"' || c == '\\') return "\\" + c;
        return c < 0x20 ? String.format("\\u%04x", (int) c) : String.valueOf(c);
    }

    public static String encode(List<Highlight> list) {
        StringBuilder out = new StringBuilder();
        for (Highlight h : list) {
            out.append(h.at().encode()).append('\t').append(h.nth).append('\t').append(oneLine(h.text)).append('\t')
                    .append(oneLine(h.note)).append('\n');
        }
        return out.toString();
    }

    private static String oneLine(String text) {
        return text.replaceAll("[\\t\\r\\n]+", " ");
    }

    public static List<Highlight> decode(String stored) {
        List<Highlight> list = new ArrayList<>();
        for (String line : (stored == null ? "" : stored).split("\n")) addLine(list, line.split("\t", -1));
        return list;
    }

    private static void addLine(List<Highlight> list, String[] fields) {
        if (fields.length == 4 && fields[1].matches("[0-9]+")) list.add(fromFields(fields));
    }

    private static Highlight fromFields(String[] fields) {
        BookPosition at = BookPosition.decode(fields[0]);
        return new Highlight(at.chapter, at.fraction, fields[2], Integer.parseInt(fields[1]), fields[3]);
    }
}
