package com.efkrdnz.magical.beast.lion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.beast.BeastRank;
import org.junit.jupiter.api.Test;

class SolarBeamsTest {
    private static final double EPS = 1e-9;
    private static final int HUNT = AshmaneRules.RAYS_HUNT;
    private static final int LOCK = AshmaneRules.RAYS_LOCK;

    @Test
    void theTriangleWaveIsAZigZagBetweenMinusOneAndOne() {
        assertEquals(1.0, SolarBeams.tri(0.0), EPS);
        assertEquals(-1.0, SolarBeams.tri(0.5), EPS);
        assertEquals(0.0, SolarBeams.tri(0.25), EPS);
        assertEquals(1.0, SolarBeams.tri(3.0), EPS);
        assertEquals(SolarBeams.tri(0.1), SolarBeams.tri(-0.9), EPS);
        for (double x = -3; x < 3; x += 0.013) {
            double v = SolarBeams.tri(x);
            assertTrue(v >= -1.0 - EPS && v <= 1.0 + EPS, "tri(" + x + ") = " + v);
        }
    }

    @Test
    void everyRayMeetsOnThePointWhenItBlows() {
        for (int n = 2; n <= 6; n++) {
            for (int i = 0; i < n; i++) {
                double[] at = SolarBeams.tipOffset(i, n, HUNT, HUNT, LOCK, 8.0);
                assertEquals(0.0, at[0], EPS);
                assertEquals(0.0, at[1], EPS);
                double[] after = SolarBeams.tipOffset(i, n, HUNT + 5, HUNT, LOCK, 8.0);
                assertEquals(0.0, Math.hypot(after[0], after[1]), EPS);
            }
        }
    }

    @Test
    void theRaysHuntOnAShrinkingOrbitThatNeverPassesItsZig() {
        double orbit = 8.0;
        int free = HUNT - LOCK;
        for (int i = 0; i < 4; i++) {
            double first = radius(SolarBeams.tipOffset(i, 4, 0, HUNT, LOCK, orbit));
            double locked = radius(SolarBeams.tipOffset(i, 4, free, HUNT, LOCK, orbit));
            assertTrue(first > orbit * (1 - SolarBeams.RADIAL_ZIG) - EPS, "it starts out on the orbit: " + first);
            assertTrue(locked < first, "it has closed in by the lock");
            for (double t = 0; t <= HUNT; t += 0.5) {
                double r = radius(SolarBeams.tipOffset(i, 4, t, HUNT, LOCK, orbit));
                assertTrue(r <= orbit * (1 + SolarBeams.RADIAL_ZIG) + EPS, "never past the zig at " + t + ": " + r);
            }
        }
    }

    @Test
    void onceLockedTheTipsOnlyRunIn() {
        int free = HUNT - LOCK;
        for (int i = 0; i < 3; i++) {
            double last = radius(SolarBeams.tipOffset(i, 3, free, HUNT, LOCK, 7.0));
            for (int t = free + 1; t <= HUNT; t++) {
                double r = radius(SolarBeams.tipOffset(i, 3, t, HUNT, LOCK, 7.0));
                assertTrue(r <= last + EPS, "ray " + i + " moved out at " + t);
                last = r;
            }
        }
    }

    @Test
    void theRaysSetOutRoundTheQuarryNotOnTopOfOneAnother() {
        int n = 6;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double[] a = SolarBeams.tipOffset(i, n, 0, HUNT, LOCK, 8.0);
                double[] b = SolarBeams.tipOffset(j, n, 0, HUNT, LOCK, 8.0);
                assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) > 2.0, "rays " + i + " and " + j + " start apart");
            }
        }
    }

    @Test
    void theTipZigZagsRatherThanCirclingSmoothly() {
        // A smooth orbit turns the same way every tick; a zig-zag reverses its swing.
        boolean reversed = false;
        double previous = Double.NaN;
        double lastAngle = angle(SolarBeams.tipOffset(1, 3, 0, HUNT, LOCK, 8.0));
        for (int t = 1; t < HUNT - LOCK; t++) {
            double a = angle(SolarBeams.tipOffset(1, 3, t, HUNT, LOCK, 8.0));
            double step = wrap(a - lastAngle);
            if (!Double.isNaN(previous) && Math.signum(step) != Math.signum(previous)) {
                reversed = true;
            }
            previous = step;
            lastAngle = a;
        }
        assertTrue(reversed, "the tip swings back and forth");
    }

    @Test
    void aBeamBendsInAZigZagWithItsEndsHeld() {
        int n = 10;
        assertEquals(0.0, SolarBeams.bend(0, n, 7L, 3.0, 1.0)[0], EPS);
        assertEquals(0.0, SolarBeams.bend(n, n, 7L, 3.0, 1.0)[1], EPS);
        for (int k = 1; k < n - 1; k++) {
            double a = SolarBeams.bend(k, n, 7L, 3.0, 1.0)[0];
            double b = SolarBeams.bend(k + 1, n, 7L, 3.0, 1.0)[0];
            assertTrue(a * b < 0, "neighbours " + k + " and " + (k + 1) + " lean opposite ways");
            assertTrue(Math.abs(a) <= 1.0 + EPS, "within the amplitude");
        }
    }

    @Test
    void aRayStraightensAsItCharges() {
        assertEquals(SolarBeams.RAY_BEND, SolarBeams.rayBend(0.0), EPS);
        assertEquals(SolarBeams.RAY_BEND * SolarBeams.RAY_BEND_CHARGED, SolarBeams.rayBend(1.0), EPS);
        assertTrue(SolarBeams.rayBend(0.5) < SolarBeams.rayBend(0.2));
    }

    @Test
    void theLanceDragsNoFasterThanItsSweep() {
        double[] east = {1, 0, 0};
        double[] north = {0, 0, -1};
        double step = Math.toRadians(2.0);
        double[] turned = SolarBeams.turn(east, north, step);
        double dot = turned[0] * east[0] + turned[1] * east[1] + turned[2] * east[2];
        assertEquals(step, Math.acos(dot), 1e-7);
        assertEquals(1.0, Math.sqrt(turned[0] * turned[0] + turned[1] * turned[1] + turned[2] * turned[2]), 1e-9);
        double[] close = {Math.cos(0.01), 0, Math.sin(0.01)};
        assertEquals(close[2], SolarBeams.turn(east, close, step)[2], EPS, "within the sweep it lands on the aim");
        double[] back = SolarBeams.turn(east, new double[]{-1, 0, 0}, step);
        assertEquals(step, Math.acos(back[0]), 1e-7, "straight behind still turns, the short way being any way");
    }

    @Test
    void theBeamsGrowWithTheRank() {
        double lastRange = 0;
        int lastRays = -1;
        for (BeastRank rank : BeastRank.values()) {
            assertTrue(AshmaneRules.lanceRange(rank) > lastRange, rank + " reaches further");
            assertTrue(AshmaneRules.rays(rank) > lastRays || rank == BeastRank.FERAL, rank + " looses more rays");
            assertTrue(AshmaneRules.lanceCharge(rank) > AshmaneRules.LANCE_LOCK + 6, rank + " gives time to read the aim");
            assertTrue(AshmaneRules.lanceCharge(rank) >= rank.warningTicks(), rank + " warns at least as long as the rank's warning");
            lastRange = AshmaneRules.lanceRange(rank);
            lastRays = AshmaneRules.rays(rank);
        }
        assertTrue(!AshmaneRules.looseRays(BeastRank.FERAL), "a Feral has only the lance");
        assertEquals(6, AshmaneRules.rays(BeastRank.APEX));
        // Standing in the whole lance is about one heavy hit.
        int pulses = (AshmaneRules.LANCE_HOLD + AshmaneRules.LANCE_PULSE - 1) / AshmaneRules.LANCE_PULSE;
        assertEquals(1.1, pulses * AshmaneRules.LANCE_SHARE, 1e-9);
    }

    private static double radius(double[] p) {
        return Math.hypot(p[0], p[1]);
    }

    private static double angle(double[] p) {
        return Math.atan2(p[1], p[0]);
    }

    private static double wrap(double a) {
        while (a > Math.PI) {
            a -= 2 * Math.PI;
        }
        while (a < -Math.PI) {
            a += 2 * Math.PI;
        }
        return a;
    }
}
