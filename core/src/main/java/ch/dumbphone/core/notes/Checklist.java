package ch.dumbphone.core.notes;

import java.util.ArrayList;
import java.util.List;

/** Lines written "- [ ] item" are boxes to tick; "- [x] item" are ticked. The note stays plain text. */
public final class Checklist {
    public static final String NEW_BOX = "- [ ] ";
    private static final String OPEN = "- [ ] ";
    private static final String DONE_LOWER = "- [x] ";
    private static final String DONE_UPPER = "- [X] ";

    public enum Kind { TEXT, OPEN, DONE }

    public static final class Line {
        public final Kind kind;
        /** The line without its box. */
        public final String text;

        Line(Kind kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    private Checklist() {}

    public static List<Line> lines(String content) {
        List<Line> lines = new ArrayList<>();
        for (String raw : content.split("\n", -1)) lines.add(line(raw));
        return lines;
    }

    private static Line line(String raw) {
        if (raw.startsWith(OPEN)) return new Line(Kind.OPEN, raw.substring(OPEN.length()));
        if (isDone(raw)) return new Line(Kind.DONE, raw.substring(DONE_LOWER.length()));
        return new Line(Kind.TEXT, raw);
    }

    private static boolean isDone(String raw) {
        return raw.startsWith(DONE_LOWER) || raw.startsWith(DONE_UPPER);
    }

    /** Ticks or unticks line {@code index}; a plain line is left alone. */
    public static String toggle(String content, int index) {
        String[] raws = content.split("\n", -1);
        Line line = line(raws[index]);
        if (line.kind != Kind.TEXT) raws[index] = (line.kind == Kind.OPEN ? DONE_LOWER : OPEN) + line.text;
        return join(raws);
    }

    /** Puts a box at the start of the line holding {@code cursor}, unless it already has one. */
    public static String insertBox(String content, int cursor) {
        int start = content.lastIndexOf('\n', cursor - 1) + 1;
        if (line(content.substring(start)).kind != Kind.TEXT) return content;
        return content.substring(0, start) + NEW_BOX + content.substring(start);
    }

    /** {done, total} boxes. */
    public static int[] progress(String content) {
        int done = 0, total = 0;
        for (Line line : lines(content)) {
            if (line.kind != Kind.TEXT) total++;
            if (line.kind == Kind.DONE) done++;
        }
        return new int[] {done, total};
    }

    private static String join(String[] raws) {
        StringBuilder out = new StringBuilder(raws[0]);
        for (int i = 1; i < raws.length; i++) out.append('\n').append(raws[i]);
        return out.toString();
    }
}
