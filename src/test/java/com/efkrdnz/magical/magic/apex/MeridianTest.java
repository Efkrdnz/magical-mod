package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Celestial Meridian's arithmetic on exact values. */
class MeridianTest {
    private static final double EPS = 1.0E-9D;
    private static final double D = 420.0D;

    @Test
    void theTimelineIsDawnTurningDusk() {
        assertEquals(Meridian.TOTAL, Meridian.TIMELINE.total());
        assertEquals(40, Meridian.DAWN_END);
        assertEquals(280, Meridian.TURNING_END);
        assertTrue(Meridian.COUNTER_FROM < Meridian.COUNTER_UNTIL && Meridian.COUNTER_UNTIL == Meridian.DAWN_END);
        assertFalse(Meridian.turning(39));
        assertTrue(Meridian.turning(40));
        assertTrue(Meridian.turning(279));
        assertFalse(Meridian.turning(280));
    }

    @Test
    void theCircleStandsThroughTheDawnAndTheDuskAndTurnsOnceAtTempoOne() {
        double theta0 = 0.3D;
        assertEquals(theta0, Meridian.angle(theta0, 1.0D, 0, false), EPS);
        assertEquals(theta0, Meridian.angle(theta0, 1.0D, 40, false), EPS);
        assertEquals(theta0 + Math.PI, Meridian.angle(theta0, 1.0D, 160, false), EPS);
        assertEquals(theta0 + 2.0D * Math.PI, Meridian.angle(theta0, 1.0D, 280, false), EPS);
        assertEquals(theta0 + 2.0D * Math.PI, Meridian.angle(theta0, 1.0D, 300, false), EPS, "the Dusk stands where the Turning stopped");
        assertEquals(theta0 + 3.0D * Math.PI, Meridian.angle(theta0, 1.5D, 280, false), EPS, "tempo 1.5 turns one and a half times");
        assertEquals(240.0D, Meridian.turnTicks(1.0D), EPS);
        assertEquals(160.0D, Meridian.turnTicks(1.5D), EPS);
    }

    @Test
    void aSolsticeNeverTurns() {
        for (int t = 0; t <= Meridian.TOTAL; t += 7) {
            assertEquals(1.1D, Meridian.angle(1.1D, 1.4D, t, true), EPS);
        }
    }

    @Test
    void theDayIsTheHalfTheCircleFaces() {
        assertTrue(Meridian.day(1.0D, 0.0D, 0.0D));
        assertFalse(Meridian.day(-1.0D, 0.0D, 0.0D));
        assertTrue(Meridian.day(0.0D, 5.0D, Math.PI / 2.0D));
        assertFalse(Meridian.day(0.0D, 5.0D, -Math.PI / 2.0D));
        assertFalse(Meridian.day(0.0D, 0.0D, 0.0D), "the centre is on the circle, in neither half");
    }

    @Test
    void pulsesFallEveryTenTicksOfTheTurningOnly() {
        assertTrue(Meridian.pulseAt(40));
        assertTrue(Meridian.pulseAt(50));
        assertFalse(Meridian.pulseAt(45));
        assertFalse(Meridian.pulseAt(30));
        assertFalse(Meridian.pulseAt(280));
    }

    @Test
    void theDayBurnsAndScorchStacksToItsCap() {
        assertEquals(5.04D, Meridian.dayBurn(D, 0), EPS);
        assertEquals(5.04D * 1.6D, Meridian.dayBurn(D, 4), EPS);
        assertEquals(5.04D * 2.2D, Meridian.dayBurn(D, 8), EPS);
        assertEquals(Meridian.dayBurn(D, 8), Meridian.dayBurn(D, 20), EPS, "Scorch stops at its cap");
        assertEquals(5.04D * 1.5D, Meridian.dayPulse(D, 0, true), EPS);
        assertEquals(Meridian.dayBurn(D, 3), Meridian.dayPulse(D, 3, false), EPS);
        assertEquals(12.0D, Meridian.rimePulse(false), EPS);
        assertEquals(18.0D, Meridian.rimePulse(true), EPS);
    }

    @Test
    void crossingsPayInWhatTheBodyCarried() {
        assertEquals(12.6D, Meridian.quench(D, 0), EPS);
        assertEquals(12.6D * 2.2D, Meridian.quench(D, 8), EPS);
        assertEquals(21.0D, Meridian.thaw(D, RimeGauge.MAX), EPS);
        assertEquals(10.5D, Meridian.thaw(D, RimeGauge.MAX / 2.0D), EPS);
        assertEquals(0.0D, Meridian.thaw(D, 0.0D), EPS);
        assertEquals(21.0D, Meridian.thaw(D, RimeGauge.MAX * 3.0D), EPS, "rime counts to its cap");
        assertEquals(84.0D, Meridian.shatter(D), EPS);
    }

    @Test
    void heatAndColdFallToNothingAtTheRim() {
        assertEquals(0.6D, Meridian.heat(0.0D), EPS);
        assertEquals(0.3D, Meridian.heat(0.5D), EPS);
        assertEquals(0.0D, Meridian.heat(1.0D), EPS);
        assertEquals(0.0D, Meridian.heat(1.4D), EPS);
        assertEquals(1.0D, Meridian.cold(0.0D), EPS);
        assertEquals(0.25D, Meridian.cold(0.75D), EPS);
        assertEquals(0.0D, Meridian.cold(1.0D), EPS);
    }

    @Test
    void theSolsticeWaveReachesTheRimOnItsTick() {
        assertEquals(0.0D, Meridian.solsticeFront(100.0D, 40), EPS);
        assertEquals(50.0D, Meridian.solsticeFront(100.0D, 100), EPS);
        assertEquals(100.0D, Meridian.solsticeFront(100.0D, Meridian.SOLSTICE_WAVE_END), EPS);
        assertEquals(100.0D, Meridian.solsticeFront(100.0D, 290), EPS);
        assertEquals(0.0D, Meridian.solsticeFront(100.0D, 10), EPS);
    }

    @Test
    void theRadiusScalesWithSizeAndTheCapWithTheDisc() {
        assertEquals(100.0D, Meridian.radius(1.0D), EPS);
        assertEquals(Meridian.EDIT_CAP, Meridian.editCap(100.0D));
        assertTrue(Meridian.editCap(150.0D) > Meridian.EDIT_CAP);
        Meridian.testRadius = 0.0D;
        assertEquals(100.0D, Meridian.castRadius(1.0D), EPS);
    }

    @Test
    void bearingsHoldEveryColumnOfTheDiscOnceInOrder() {
        Meridian.Bearings bearings = Meridian.Bearings.of(10);
        int expected = 0;
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                if (x * x + z * z <= 100) {
                    expected++;
                }
            }
        }
        assertEquals(expected, bearings.size());
        Set<Long> seen = new HashSet<>();
        double last = -1.0D;
        for (int i = 0; i < bearings.size(); i++) {
            int dx = bearings.dx(i);
            int dz = bearings.dz(i);
            assertTrue(seen.add(((long) dx << 32) ^ (dz & 0xFFFFFFFFL)), "a column twice: " + dx + "," + dz);
            double bearing = Meridian.Bearings.wrap(Math.atan2(dz, dx));
            assertTrue(bearing >= last - EPS, "out of order at " + i);
            last = bearing;
        }
        assertEquals(bearings.dx(0), bearings.dx(bearings.size()), "a unit past the last wraps to the first");
    }

    @Test
    void unitsCountWholeTurnsAndThePartOfOne() {
        Meridian.Bearings bearings = Meridian.Bearings.of(10);
        int n = bearings.size();
        assertEquals(0L, bearings.unitsAt(0.0D));
        assertEquals((long) n, bearings.unitsAt(2.0D * Math.PI));
        assertEquals(3L * n, bearings.unitsAt(6.0D * Math.PI));
        long half = bearings.unitsAt(Math.PI);
        assertTrue(half > n * 0.4D && half < n * 0.6D, "half a turn passes about half the columns: " + half);
        assertTrue(bearings.unitsAt(-0.5D) < 0L, "a circle behind its start counts backwards");
        assertTrue(bearings.unitsAt(1.0D) <= bearings.unitsAt(1.2D));
    }
}
