package ch.dumbphone.core.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the path data of an SVG icon (KOReader's menu icons) as absolute moves, lines, cubic curves and closes, ready
 * to draw. It knows M L H V C A Z, in capitals (absolute) or not (relative); an arc becomes {@value #ARC_STEPS}
 * lines on its ellipse. Any other command ends the path.
 */
public final class SvgPath {
    public static final int ARC_STEPS = 12;

    /** One step: {@code op} is M, L, C or Z; the points are x, y pairs (three pairs for C, none for Z). */
    public static final class Step {
        public final char op;
        public final float[] points;

        Step(char op, float... points) {
            this.op = op;
            this.points = points;
        }

        void drawWith(Pen pen) {
            DRAWERS.get(op).draw(pen, points);
        }
    }

    private interface Drawer {
        void draw(Pen pen, float[] p);
    }

    private static final Map<Character, Drawer> DRAWERS = new HashMap<>();

    static {
        DRAWERS.put('M', (pen, p) -> pen.move(p[0], p[1]));
        DRAWERS.put('L', (pen, p) -> pen.line(p[0], p[1]));
        DRAWERS.put('C', (pen, p) -> pen.curve(p[0], p[1], p[2], p[3], p[4], p[5]));
        DRAWERS.put('Z', (pen, p) -> pen.close());
    }

    /** What draws a path: Android's Path, in the app. */
    public interface Pen {
        void move(float x, float y);

        void line(float x, float y);

        void curve(float x1, float y1, float x2, float y2, float x, float y);

        void close();
    }

    private final List<Step> steps = new ArrayList<>();
    private final Map<Character, Runnable> commands = new HashMap<>();
    private final Numbers in;
    private boolean relative;
    private float x;
    private float y;
    private float startX;
    private float startY;

    private SvgPath(String data) {
        in = new Numbers(data == null ? "" : data);
        commands.put('M', this::move);
        commands.put('L', () -> line(nextX(), nextY()));
        commands.put('H', () -> line(nextX(), y));
        commands.put('V', () -> line(x, nextY()));
        commands.put('C', this::curve);
        commands.put('A', this::arc);
        commands.put('Z', this::close);
    }

    /** Draws {@code data} with {@code pen}. */
    public static void draw(String data, Pen pen) {
        for (Step s : parse(data)) s.drawWith(pen);
    }

    public static List<Step> parse(String data) {
        SvgPath path = new SvgPath(data);
        path.read();
        return path.steps;
    }

    private void read() {
        char command = 0;
        while (in.more()) {
            if (in.atCommand()) command = in.command();
            if (!step(command)) return;
            if (command == 'M') command = 'L';
            if (command == 'm') command = 'l';
        }
    }

    /** One command with its numbers; false for one it does not know. */
    private boolean step(char command) {
        Runnable action = commands.get(Character.toUpperCase(command));
        if (action == null) return false;
        relative = Character.isLowerCase(command);
        action.run();
        return true;
    }

    /** The next number, as an x: moved by the pen's place when the command is relative. */
    private float nextX() {
        return in.next() + (relative ? x : 0);
    }

    private float nextY() {
        return in.next() + (relative ? y : 0);
    }

    private void move() {
        x = nextX();
        y = nextY();
        startX = x;
        startY = y;
        steps.add(new Step('M', x, y));
    }

    private void line(float toX, float toY) {
        x = toX;
        y = toY;
        steps.add(new Step('L', x, y));
    }

    private void curve() {
        float[] p = new float[6];
        for (int i = 0; i < 6; i += 2) {
            p[i] = nextX();
            p[i + 1] = nextY();
        }
        x = p[4];
        y = p[5];
        steps.add(new Step('C', p));
    }

    private void close() {
        x = startX;
        y = startY;
        steps.add(new Step('Z'));
    }

    private void arc() {
        float rx = Math.abs(in.next());
        float ry = Math.abs(in.next());
        double turn = Math.toRadians(in.next());
        boolean large = in.next() != 0;
        boolean sweep = in.next() != 0;
        float toX = nextX();
        float toY = nextY();
        if (rx == 0 || ry == 0) line(toX, toY);
        else new Arc(x, y, toX, toY, rx, ry, turn, large, sweep).addTo(this);
        x = toX;
        y = toY;
    }

    /** The SVG arc from its two ends to its centre and angles (SVG 1.1, appendix F.6.5), then cut in lines. */
    private static final class Arc {
        final double cos;
        final double sin;
        double rx;
        double ry;
        double cx;
        double cy;
        double start;
        double span;
        final float endX;
        final float endY;

        Arc(float x1, float y1, float x2, float y2, double rx, double ry, double turn, boolean large, boolean sweep) {
            cos = Math.cos(turn);
            sin = Math.sin(turn);
            endX = x2;
            endY = y2;
            double dx = (x1 - x2) / 2.0;
            double dy = (y1 - y2) / 2.0;
            double px = cos * dx + sin * dy;
            double py = -sin * dx + cos * dy;
            double grow = Math.max(1, Math.sqrt(px * px / (rx * rx) + py * py / (ry * ry)));
            this.rx = rx * grow;
            this.ry = ry * grow;
            centre(px, py, large == sweep ? -1 : 1, (x1 + x2) / 2.0, (y1 + y2) / 2.0);
            start = angle(1, 0, (px - pcx) / this.rx, (py - pcy) / this.ry);
            span = angle((px - pcx) / this.rx, (py - pcy) / this.ry, (-px - pcx) / this.rx, (-py - pcy) / this.ry);
            if (!sweep && span > 0) span -= 2 * Math.PI;
            if (sweep && span < 0) span += 2 * Math.PI;
        }

        double pcx;
        double pcy;

        private void centre(double px, double py, int sign, double midX, double midY) {
            double a = rx * rx * ry * ry - rx * rx * py * py - ry * ry * px * px;
            double b = rx * rx * py * py + ry * ry * px * px;
            double k = sign * Math.sqrt(Math.max(0, a / b));
            pcx = k * rx * py / ry;
            pcy = -k * ry * px / rx;
            cx = cos * pcx - sin * pcy + midX;
            cy = sin * pcx + cos * pcy + midY;
        }

        private static double angle(double ux, double uy, double vx, double vy) {
            return Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy);
        }

        void addTo(SvgPath path) {
            for (int i = 1; i < ARC_STEPS; i++) {
                double t = start + span * i / ARC_STEPS;
                double ex = rx * Math.cos(t);
                double ey = ry * Math.sin(t);
                path.line((float) (cos * ex - sin * ey + cx), (float) (sin * ex + cos * ey + cy));
            }
            path.line(endX, endY);
        }
    }

    /** The numbers and commands of path data, one at a time; separators are spaces and commas. */
    private static final class Numbers {
        private final String text;
        private int at;

        Numbers(String text) {
            this.text = text;
        }

        boolean more() {
            skip();
            return at < text.length();
        }

        boolean atCommand() {
            return Character.isLetter(text.charAt(at));
        }

        char command() {
            return text.charAt(at++);
        }

        float next() {
            skip();
            int from = at;
            if (at < text.length() && "+-".indexOf(text.charAt(at)) >= 0) at++;
            boolean dot = false;
            while (at < text.length() && partOfNumber(text.charAt(at), dot)) {
                dot |= text.charAt(at) == '.';
                if ("eE".indexOf(text.charAt(at)) >= 0 && at + 1 < text.length() && "+-".indexOf(text.charAt(at + 1)) >= 0) at++;
                at++;
            }
            return from == at ? 0 : Float.parseFloat(text.substring(from, at));
        }

        private static boolean partOfNumber(char c, boolean dotSeen) {
            return Character.isDigit(c) || c == '.' && !dotSeen || c == 'e' || c == 'E';
        }

        private void skip() {
            while (at < text.length() && (text.charAt(at) == ',' || Character.isWhitespace(text.charAt(at)))) at++;
        }
    }
}
