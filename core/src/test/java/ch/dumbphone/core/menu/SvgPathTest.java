package ch.dumbphone.core.menu;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.List;
import org.junit.Test;

public class SvgPathTest {
    private static String ops(List<SvgPath.Step> steps) {
        StringBuilder out = new StringBuilder();
        for (SvgPath.Step s : steps) out.append(s.op);
        return out.toString();
    }

    @Test public void movesAndLinesAbsoluteAndRelativeWithHorizontalAndVertical() {
        List<SvgPath.Step> steps = SvgPath.parse("M 23,6 V 18.5 L 28,15 33,18 V 6 m 2,1 h 6 v -2 H 1 Z");
        assertEquals("MLLLLMLLLZ", ops(steps));
        assertArrayEquals(new float[] {23, 6}, steps.get(0).points, 1e-6f);
        assertArrayEquals(new float[] {23, 18.5f}, steps.get(1).points, 1e-6f);
        assertArrayEquals(new float[] {33, 18}, steps.get(3).points, 1e-6f);
        assertArrayEquals(new float[] {35, 7}, steps.get(5).points, 1e-6f);
        assertArrayEquals(new float[] {41, 7}, steps.get(6).points, 1e-6f);
        assertArrayEquals(new float[] {41, 5}, steps.get(7).points, 1e-6f);
        assertArrayEquals(new float[] {1, 5}, steps.get(8).points, 1e-6f);
    }

    @Test public void aRelativeMoveFollowedByPairsDrawsLinesAndCloseReturnsToTheStart() {
        List<SvgPath.Step> steps = SvgPath.parse("m 21,29 h 6 z l 1,1");
        assertEquals("MLZL", ops(steps));
        assertArrayEquals(new float[] {22, 30}, steps.get(3).points, 1e-6f);
        assertEquals("ML", ops(SvgPath.parse("M6.5,41.9 21.5,26.9")));
    }

    @Test public void curvesAbsoluteAndRelative() {
        List<SvgPath.Step> steps = SvgPath.parse("M 10,10 c 1,1 2,2 3,3 C 1,2 3,4 5,6");
        assertEquals("MCC", ops(steps));
        assertArrayEquals(new float[] {11, 11, 12, 12, 13, 13}, steps.get(1).points, 1e-6f);
        assertArrayEquals(new float[] {1, 2, 3, 4, 5, 6}, steps.get(2).points, 1e-6f);
    }

    @Test public void anArcBecomesLinesOnItsCircleEndingAtItsEnd() {
        List<SvgPath.Step> steps = SvgPath.parse("M 34,24 A 10,10 0 0 1 14,24");
        assertEquals(1 + SvgPath.ARC_STEPS, steps.size());
        float[] end = steps.get(steps.size() - 1).points;
        assertArrayEquals(new float[] {14, 24}, end, 1e-4f);
        float[] middle = steps.get(SvgPath.ARC_STEPS / 2).points;
        assertEquals(10, Math.hypot(middle[0] - 24, middle[1] - 24), 1e-3);
        assertEquals(34, middle[1], 1e-3); // sweep 1: through the bottom (y grows downwards)
    }

    @Test public void theOtherSweepAndARelativeArcGoThroughTheTop() {
        List<SvgPath.Step> steps = SvgPath.parse("M 34,24 a 10,10 0 0 0 -20,0");
        float[] middle = steps.get(SvgPath.ARC_STEPS / 2).points;
        assertEquals(14, middle[1], 1e-3);
    }

    @Test public void anArcTooSmallForItsEndsIsScaledUpAndAZeroRadiusIsALine() {
        List<SvgPath.Step> steps = SvgPath.parse("M 0,0 A 1,1 0 0 1 10,0");
        float[] middle = steps.get(SvgPath.ARC_STEPS / 2).points;
        assertEquals(5, Math.hypot(middle[0] - 5, middle[1]), 1e-3);
        assertEquals("ML", ops(SvgPath.parse("M 0,0 A 0,3 0 0 1 10,0")));
    }

    @Test public void theLargeArcFlagTakesTheLongWay() {
        List<SvgPath.Step> steps = SvgPath.parse("M 24,14 A 10,10 0 1 1 14,24");
        float[] middle = steps.get(SvgPath.ARC_STEPS / 2).points;
        assertEquals(10, Math.hypot(middle[0] - 24, middle[1] - 24), 1e-3);
        assertEquals(true, middle[0] > 30); // three quarters, round by the right
    }

    private static double[] onEllipse(double t) {
        double phi = Math.toRadians(30);
        double x = 4 * Math.cos(t);
        double y = 2 * Math.sin(t);
        return new double[] {10 + Math.cos(phi) * x - Math.sin(phi) * y, 10 + Math.sin(phi) * x + Math.cos(phi) * y};
    }

    private static void arcFollowsTheEllipse(double start, double span) {
        double[] from = onEllipse(start);
        double[] to = onEllipse(start + span);
        List<SvgPath.Step> steps = SvgPath.parse(String.format(java.util.Locale.ROOT, "M %f,%f A 4,2 30 0 1 %f,%f",
                from[0], from[1], to[0], to[1]));
        for (int i = 1; i <= SvgPath.ARC_STEPS; i++) {
            double[] p = onEllipse(start + span * i / SvgPath.ARC_STEPS);
            assertArrayEquals(new float[] {(float) p[0], (float) p[1]}, steps.get(i).points, 1e-3f);
        }
    }

    @Test public void aTurnedEllipseHasEachPointWhereItsAngleSays() {
        arcFollowsTheEllipse(0, Math.PI / 2);
        arcFollowsTheEllipse(Math.PI / 18, Math.PI / 4);
    }

    @Test public void aPlusSignAndAnExponentSignAreReadAndAMissingNumberIsZero() {
        List<SvgPath.Step> steps = SvgPath.parse("M +5,1e-1 L 2E+1,+3 M 7");
        assertArrayEquals(new float[] {5, 0.1f}, steps.get(0).points, 1e-6f);
        assertArrayEquals(new float[] {20, 3}, steps.get(1).points, 1e-6f);
        assertArrayEquals(new float[] {7, 0}, steps.get(2).points, 1e-6f);
    }

    @Test(expected = NumberFormatException.class) public void anExponentWithNoDigitsIsAnError() {
        SvgPath.parse("M 2,1e");
    }

    @Test public void numbersMayBeGluedWithSignsAndExponents() {
        List<SvgPath.Step> steps = SvgPath.parse("M1-2L.5.5 1e1,-1E0");
        assertArrayEquals(new float[] {1, -2}, steps.get(0).points, 1e-6f);
        assertArrayEquals(new float[] {.5f, .5f}, steps.get(1).points, 1e-6f);
        assertArrayEquals(new float[] {10, -1}, steps.get(2).points, 1e-6f);
    }

    @Test public void nothingOrAnUnknownCommandStopsTheParse() {
        assertEquals(0, SvgPath.parse("").size());
        assertEquals(0, SvgPath.parse(null).size());
        assertEquals("M", ops(SvgPath.parse("M 1,1 Q 2,2 3,3")));
    }
    @Test public void aPenDrawsEachStepInOrder() {
        StringBuilder drawn = new StringBuilder();
        SvgPath.draw("M 1,2 L 3,4 C 5,6 7,8 9,10 Z", new SvgPath.Pen() {
            @Override public void move(float x, float y) {
                drawn.append("M").append((int) x).append((int) y);
            }

            @Override public void line(float x, float y) {
                drawn.append("L").append((int) x).append((int) y);
            }

            @Override public void curve(float x1, float y1, float x2, float y2, float x, float y) {
                drawn.append("C").append((int) x1).append((int) y2).append((int) x).append((int) y);
            }

            @Override public void close() {
                drawn.append("Z");
            }
        });
        assertEquals("M12L34C58910Z", drawn.toString());
    }
}
