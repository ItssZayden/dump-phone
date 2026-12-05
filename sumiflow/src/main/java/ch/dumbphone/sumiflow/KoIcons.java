package ch.dumbphone.sumiflow;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import ch.dumbphone.core.menu.SvgPath;
import java.util.HashMap;
import java.util.Map;

/**
 * KOReader's menu icons ("mdlight" set, resources/icons/mdlight/*.svg), drawn from their own shapes: the same
 * rectangles, circles and paths, in a 48 by 48 box. A view shows one, in one colour.
 */
final class KoIcons {
    /** One drawn shape: a path, possibly filled; strokes are 2 units wide unless said. */
    private static final class Shape {
        final Path path;
        final float stroke;
        final boolean filled;

        Shape(Path path, float stroke, boolean filled) {
            this.path = path;
            this.stroke = stroke;
            this.filled = filled;
        }
    }

    /** An icon: its shapes and the left and top of its view box (always 40 or 48 units wide). */
    private static final class Icon {
        final Shape[] shapes;
        final float left;
        final float top;
        final float size;

        Icon(float left, float top, float size, Shape... shapes) {
            this.left = left;
            this.top = top;
            this.size = size;
            this.shapes = shapes;
        }
    }

    private static final Map<String, Icon> ICONS = new HashMap<>();

    static {
        ICONS.put("appbar.navigation", new Icon(0, 0, 48, rect(11, 6, 26, 36, 3.09f),
                line("M 23,6 V 18.333333 L 28,15 33,18.333333 V 6")));
        ICONS.put("appbar.typeset", new Icon(0, 0, 48, rect(11, 6, 26, 36, 3.09f), line("M 15,36 H 33"),
                line("M 15,30 H 33"), line("M 15,24 H 33"), line("M 15,18 H 33"), line("M 15,12 H 33")));
        ICONS.put("appbar.settings", new Icon(0, 0, 48, thin("m 20.145359,6.6541203 -0.301144,4.5108827 a 13.491239,"
                + "13.491239 0 0 0 -4.882292,2.819458 l -4.056657,-1.995077 -1.9273208,3.337676 -1.9273189,3.337676 "
                + "3.7567677,2.51706 a 13.491239,13.491239 0 0 0 -0.298634,2.818203 13.491239,13.491239 0 0 0 "
                + "0.298634,2.818204 l -3.7567677,2.517059 1.9273189,3.337677 1.9273208,3.337677 4.056657,-1.995076 a "
                + "13.491239,13.491239 0 0 0 4.882292,2.81946 l 0.301144,4.51088 h 3.854639 3.854642 L 28.155784,36.835 "
                + "a 13.491239,13.491239 0 0 0 4.882291,-2.81946 l 4.056658,1.995076 1.92732,-3.337677 1.92732,-3.337677 "
                + "-3.75677,-2.517059 a 13.491239,13.491239 0 0 0 0.298637,-2.818204 13.491239,13.491239 0 0 0 "
                + "-0.298637,-2.818203 l 3.75677,-2.51706 -1.92732,-3.337676 -1.92732,-3.337676 -4.056658,1.995077 A "
                + "13.491239,13.491239 0 0 0 28.155784,11.165003 L 27.85464,6.6541203 h -3.854642 z"),
                circle(24, 24, 5.29f)));
        ICONS.put("appbar.tools", new Icon(0, 0, 48, thin("m 40.467883,38.234366 -2.422047,2.42205 c -0.665273,"
                + "0.661327 -1.739716,0.661327 -2.40499,0 L 15.377507,20.427189 c -0.554664,0.160689 -1.128271,0.246729 "
                + "-1.705669,0.25585 -4.6814264,-0.0033 -7.9688911,-4.61275 -6.4474257,-9.040041 l 4.3323977,4.332397 "
                + "0.904005,-0.904005 2.422048,-2.422048 0.904005,-0.904005 -4.332398,-4.3323971 c 4.427291,-1.5214653 "
                + "9.036699,1.7659987 9.040042,6.4474271 -0.0091,0.577397 -0.09516,1.151004 -0.255851,1.705667 l "
                + "20.229222,20.263339 c 0.66133,0.665273 0.66133,1.73972 0,2.404993 M 7.3438089,35.829373 c -0.6613276,"
                + "0.665273 -0.6613276,1.73972 0,2.404993 l 2.422049,2.42205 c 0.6652751,0.661327 1.7397181,0.661327 "
                + "2.4049931,0 l 9.330005,-9.31295 -4.827042,-4.827041 z M 37.551193,7.0376926 30.728521,10.449029 v "
                + "3.411338 l -3.701301,3.701299 3.411337,3.411336 3.701299,-3.7013 h 3.411337 l 3.411337,-6.822673 z")));
        ICONS.put("appbar.search", new Icon(0, 0, 48, circle(29.67f, 17.96f, 11.67f),
                thin("M 6.4711313,41.89797 21.471131,26.897968")));
        ICONS.put("appbar.filebrowser", new Icon(0, 0, 48, rect(12, 7, 24, 34, 0.98f), line("M 12,24 H 36"),
                line("m 21,29 h 6"), line("m 21,11 h 6")));
        ICONS.put("appbar.menu", new Icon(4, 2, 40, line("M 8,11 H 40"), line("M 8,23 H 40"), line("M 8,34 H 40")));
        // The bottom menu's tabs.
        ICONS.put("appbar.rotation", new Icon(0, 0, 48, line("m 39,20 1.485714,-1e-6 C 41.87863,19.999998 43,21.155335 "
                + "43,22.590438 V 24 m 0,3 v 6 m 0,3 v 1.409562 C 43,38.844666 41.87863,40 40.485714,40 H 39 m -3,0 h -5 "
                + "m -3,0 H 22 M 25,20.000006 28,20 m 3,0 h 5"), rect(6, 10, 19, 30, 2.57f),
                moved(thin("m 26.343863,5.1077763 c 6.403668,0.3263125 9.324525,2.1415081 11.18675,6.5671527"),
                        1, 2.3668145f, 0.61145338f),
                moved(thin("m 32.850146,10.883255 4.82549,1.035239 1.038824,-4.8422044"), 1, 2.3668145f, 0.61145338f),
                moved(thin("m 30.427529,2.3363607 -4.083666,2.7714156 2.781015,4.09781"), 1, 2.3668145f, 0.61145338f)));
        ICONS.put("appbar.crop", new Icon(0, 0, 48,
                line("M 43,35 H 19.878049 C 16.06761,35 13,31.93239 13,28.121953 V 4.9999999"),
                line("m 5,13 h 8.333333 M 18,13 28.195641,13 c 3.810439,0 6.905789,3.067711 6.878049,6.878049 L 35,30 "
                        + "m 0,4.333333 V 43")));
        ICONS.put("appbar.pageview", new Icon(0, 0, 48, rect(11, 6, 26, 36, 3.09f), line("M 15,11 H 33"),
                line("M 15,15 H 33"), line("M 15,19 H 26"), line("M 15,27 H 33"), line("M 15,31 H 33"),
                line("M 15,35 H 26.127273")));
        ICONS.put("appbar.textsize", new Icon(0, 0, 48, fill("M 17.177734,8.0117188 3.1660156,42 H 5 L 18.666016,"
                + "9.3339844 28.988281,33.849609 29.943359,31.583984 20.166016,8.0117188 Z"),
                line("M 9,30.666666 H 28.101993"),
                fill("M 35.276693,23.666667 27.557291,42 h 1.946615 L 36.5,25.384766 43.496093,42 h 1.946613 "
                        + "l -7.7194,-18.333333 z"),
                line("M 31.333333,35 H 41.5")));
        float c = 0.94893046f;
        float t = 1.2256689f;
        ICONS.put("appbar.contrast", new Icon(0, 0, 48, circle(24, 24, 18),
                moved(thin("M 34.647367,34.647367 A 15.057651,15.057651 0 0 1 19.263695,38.293364 15.057651,15.057651 "
                        + "0 0 1 9.1013336,26.182334 15.057651,15.057651 0 0 1 15.363286,11.665495 Z"), c, t, t),
                moved(thin("M 17.725455,14.967274 8.9454555,23.747273"), c, t, t),
                moved(thin("M 21.489092,18.73091 9.965965,30.254037"), c, t, t),
                moved(thin("M 25.252728,22.494546 13.224147,34.52313"), c, t, t),
                moved(thin("M 28.640001,26.634546 17.364146,37.910402"), c, t, t),
                moved(thin("m 32.027273,31.527274 -7.888581,7.51222"), c, t, t)));
        // KOReader's « ▸ » after the text of an entry that opens a sub-menu: a small full triangle.
        ICONS.put("sub", new Icon(0, 0, 48, fill("M 18,14 L 34,24 18,34 Z")));
        ICONS.put("dogear", new Icon(0, 0, 48, fill("M 0,0 H 48 V 48 Z")));
        ICONS.put("chevron.up", new Icon(0, 0, 48,
                fill("M 23.999999,18.682479 8.0000001,33.833334 V 29.727073 L 24.000112,14.166666 40,29.727073 v 4.106261 z")));
        ICONS.put("chevron.left", new Icon(0, 0, 48,
                fill("M 18.682479,24.000001 33.833334,40 H 29.727073 L 14.166666,23.999888 29.727073,8.0000003 h 4.106261 z")));
        ICONS.put("chevron.right", new Icon(0, 0, 48,
                fill("M 29.317521,24.000001 14.166666,40 h 4.106261 L 33.833334,23.999888 18.272927,8.0000003 h -4.106261 z")));
    }

    private KoIcons() {}

    private static Shape line(String data) {
        return new Shape(path(data), 2, false);
    }

    private static Shape thin(String data) {
        return new Shape(path(data), 1.8f, false);
    }

    private static Shape fill(String data) {
        return new Shape(path(data), 0, true);
    }

    /** A shape scaled by {@code scale}, then moved: an SVG group's "transform". */
    private static Shape moved(Shape shape, float scale, float dx, float dy) {
        Matrix m = new Matrix();
        m.setScale(scale, scale);
        m.postTranslate(dx, dy);
        shape.path.transform(m);
        return shape;
    }

    private static Shape rect(float x, float y, float w, float h, float round) {
        Path p = new Path();
        p.addRoundRect(new RectF(x, y, x + w, y + h), round, round, Path.Direction.CW);
        return new Shape(p, 2, false);
    }

    private static Shape circle(float x, float y, float r) {
        Path p = new Path();
        p.addCircle(x, y, r, Path.Direction.CW);
        return new Shape(p, 1.8f, false);
    }

    private static Path path(String data) {
        Path p = new Path();
        SvgPath.draw(data, new SvgPath.Pen() {
            @Override public void move(float x, float y) {
                p.moveTo(x, y);
            }

            @Override public void line(float x, float y) {
                p.lineTo(x, y);
            }

            @Override public void curve(float x1, float y1, float x2, float y2, float x, float y) {
                p.cubicTo(x1, y1, x2, y2, x, y);
            }

            @Override public void close() {
                p.close();
            }
        });
        return p;
    }

    /** Draws {@code icon} in the middle of {@code box}, as large as the box's smaller side. */
    private static void paint(Canvas canvas, Icon icon, Paint paint, RectF box) {
        float side = Math.min(box.width(), box.height());
        float scale = side / icon.size;
        canvas.save();
        canvas.translate(box.centerX() - side / 2f, box.centerY() - side / 2f);
        canvas.scale(scale, scale);
        canvas.translate(-icon.left, -icon.top);
        for (Shape s : icon.shapes) {
            paint.setStyle(s.filled ? Paint.Style.FILL : Paint.Style.STROKE);
            paint.setStrokeWidth(s.stroke);
            canvas.drawPath(s.path, paint);
        }
        canvas.restore();
    }

    private static Paint pen(int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStrokeJoin(Paint.Join.MITER);
        return paint;
    }

    /** One icon as a drawing {@code size} pixels square, to put beside a text. */
    static Drawable drawable(String name, int color, int size) {
        Icon icon = ICONS.get(name);
        Paint paint = pen(color);
        Drawable drawn = new Drawable() {
            @Override public void draw(Canvas canvas) {
                paint(canvas, icon, paint, new RectF(getBounds()));
            }

            @Override public void setAlpha(int alpha) {
                paint.setAlpha(alpha);
            }

            @Override public void setColorFilter(ColorFilter filter) {
                paint.setColorFilter(filter);
            }

            @Override public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
        drawn.setBounds(0, 0, size, size);
        return drawn;
    }

    /** A square view with one icon in it, drawn in {@code color}; dimmed, it is greyed. */
    static final class IconView extends View {
        private final Icon icon;
        private final Paint paint;

        IconView(Context context, String name, int color) {
            super(context);
            icon = ICONS.get(name);
            paint = pen(color);
        }

        void setColor(int color) {
            paint.setColor(color);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            paint(canvas, icon, paint, new RectF(getPaddingLeft(), getPaddingTop(), getWidth() - getPaddingRight(),
                    getHeight() - getPaddingBottom()));
        }
    }
}
