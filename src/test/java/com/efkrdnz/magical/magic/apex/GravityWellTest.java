package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Gravity points at the core inside 20, blends back to the world's by 40, is capped, and comes back over the Settle. */
class GravityWellTest {
    private static final double EPS = 1.0E-9D;

    @Test
    void theCoreOwnsGravityInsideTwentyAndNothingPastForty() {
        assertEquals(1.0D, GravityWell.blend(0.0D), EPS);
        assertEquals(1.0D, GravityWell.blend(20.0D), EPS);
        assertEquals(0.5D, GravityWell.blend(30.0D), EPS);
        assertEquals(0.0D, GravityWell.blend(40.0D), EPS);
        assertEquals(0.0D, GravityWell.blend(55.0D), EPS);
    }

    @Test
    void theWellPullsOnlyInTheFallAndRampsOutOverTheSettle() {
        assertEquals(0.0D, GravityWell.strength(0), EPS, "the Lensing pulls nothing");
        assertEquals(0.0D, GravityWell.strength(69), EPS);
        assertEquals(1.0D, GravityWell.strength(70), EPS, "the Fall begins at 70");
        assertEquals(1.0D, GravityWell.strength(229), EPS);
        assertEquals(1.0D, GravityWell.strength(230), EPS, "the Settle starts from full");
        assertEquals(0.5D, GravityWell.strength(240), EPS, "and is half gone ten ticks in");
        assertEquals(0.0D, GravityWell.strength(250), EPS, "and all gone at 250");
        assertEquals(0.0D, GravityWell.strength(300), EPS);
        assertEquals(1.0D, GravityWell.strength(400, 500), EPS, "a longer Fall holds as long as it is told to");
    }

    @Test
    void fullStrengthDownTowardTheCoreIsOneVanillaGravity() {
        double[] a = GravityWell.acceleration(0.0D, -10.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D);
        assertEquals(0.0D, a[0], EPS);
        assertEquals(-0.08D, a[1], EPS);
        assertEquals(0.0D, a[2], EPS);
        double[] half = GravityWell.acceleration(30.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D);
        assertEquals(0.04D, half[0], EPS, "half way out of the blend is half the pull");
        double[] none = GravityWell.acceleration(45.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D);
        assertEquals(0.0D, none[0], EPS, "past forty the world has its gravity back");
    }

    @Test
    void theSpeedTowardTheCoreIsCapped() {
        double[] atCap = GravityWell.acceleration(10.0D, 0.0D, 0.0D, GravityWell.MAX_SPEED, 0.0D, 0.0D, 1.0D);
        assertEquals(0.0D, atCap[0], EPS, "a body already at the cap gains nothing");
        double[] near = GravityWell.acceleration(10.0D, 0.0D, 0.0D, GravityWell.MAX_SPEED - 0.05D, 0.0D, 0.0D, 1.0D);
        assertEquals(0.05D, near[0], EPS, "and one just under it gains only the room left");
        double[] away = GravityWell.acceleration(10.0D, 0.0D, 0.0D, -3.0D, 0.0D, 0.0D, 1.0D);
        assertEquals(0.08D, away[0], EPS, "a body flying out is pulled in full");
    }

    @Test
    void theGravityCutMovesInQuarters() {
        assertEquals(1.0D, GravityWell.gravityCut(10.0D, 1.0D), EPS);
        assertEquals(0.5D, GravityWell.gravityCut(30.0D, 1.0D), EPS);
        assertEquals(0.25D, GravityWell.gravityCut(35.0D, 1.0D), EPS);
        assertEquals(0.0D, GravityWell.gravityCut(39.0D, 1.0D), EPS);
        assertEquals(0.0D, GravityWell.gravityCut(10.0D, 0.0D), EPS);
        Set<Double> seen = new HashSet<>();
        for (double d = 0.0D; d <= 45.0D; d += 0.1D) {
            for (int tick = 0; tick <= 260; tick++) {
                seen.add(GravityWell.gravityCut(d, GravityWell.strength(tick)));
            }
        }
        assertEquals(GravityWell.CUT_STEPS + 1, seen.size(), "nothing but whole quarters is ever synced");
    }

    @Test
    void aWiderFieldOwnsGravityInsideHalfItsReach() {
        assertEquals(1.0D, GravityWell.blend(50.0D, 100.0D), EPS);
        assertEquals(0.5D, GravityWell.blend(75.0D, 100.0D), EPS);
        assertEquals(0.0D, GravityWell.blend(100.0D, 100.0D), EPS);
        assertEquals(GravityWell.blend(30.0D), GravityWell.blend(30.0D, GravityWell.FADE_RADIUS), EPS, "a bare well is a field of forty");
        assertEquals(0.5D, GravityWell.gravityCut(75.0D, 1.0D, 100.0D), EPS);
        double[] far = GravityWell.acceleration(70.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D, 100.0D, 1.0D);
        assertEquals(0.08D * 0.6D, far[0], EPS, "seventy out of a hundred is six tenths of the pull");
    }

    @Test
    void tempoScalesThePullAndTheTopSpeed() {
        double[] fast = GravityWell.acceleration(10.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D, 100.0D, 1.6D);
        assertEquals(0.128D, fast[0], EPS);
        double top = GravityWell.MAX_SPEED * Math.sqrt(1.6D);
        double[] capped = GravityWell.acceleration(10.0D, 0.0D, 0.0D, top - 0.01D, 0.0D, 0.0D, 1.0D, 100.0D, 1.6D);
        assertEquals(0.01D, capped[0], 1.0E-9D, "the cap is the tempo's square root of the base");
    }

    @Test
    void theCoreGrowsWithTheReach() {
        assertEquals(4.0D, GravityWell.coreRadius(100.0D), EPS);
        assertEquals(4.0D * Math.sqrt(1.5D), GravityWell.coreRadius(150.0D), EPS);
        assertEquals(GravityWell.CORE_RADIUS, GravityWell.coreRadius(GravityWell.FADE_RADIUS), EPS, "a bare well pins at three");
        assertTrue(GravityWell.pinned(4.0D, 4.0D));
        assertFalse(GravityWell.pinned(4.01D, 4.0D));
    }

    @Test
    void aPinnedBodySettlesOnTheCore() {
        assertTrue(GravityWell.pinned(GravityWell.CORE_RADIUS));
        assertFalse(GravityWell.pinned(GravityWell.CORE_RADIUS + 0.01D));
        double x = 2.0D;
        double v = 0.8D;
        for (int i = 0; i < 60; i++) {
            v = GravityWell.pin(-x, 0.0D, 0.0D, v, 0.0D, 0.0D)[0];
            x += v;
        }
        assertEquals(0.0D, x, 1.0E-3D, "a body flung through the core comes to rest on it");
    }
}
