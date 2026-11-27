package com.efkrdnz.magical.beast.lion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SunRingTest {
    private static final double EPS = 1e-9;

    @Test
    void theRingClosesOnTheLion() {
        assertEquals(SunRing.START_RADIUS, SunRing.radius(0), EPS);
        assertEquals(SunRing.END_RADIUS, SunRing.radius(SunRing.CLOSE_TICKS), EPS);
        assertEquals(SunRing.END_RADIUS, SunRing.radius(10 * SunRing.CLOSE_TICKS), EPS);
        assertTrue(SunRing.radius(40) < SunRing.radius(20));
    }

    @Test
    void theGapIsBehindAndWiderTheThinnerTheMane() {
        assertEquals(30.0, SunRing.gap(3), EPS);
        assertEquals(75.0, SunRing.gap(0), EPS);
        // A lion facing +Z (yaw 0): its back is -Z.
        double gap = SunRing.gapYaw(0);
        assertTrue(SunRing.inGap(SunRing.bearing(0, -10), gap, 3), "straight behind");
        assertFalse(SunRing.inGap(SunRing.bearing(0, 10), gap, 3), "in front");
        assertFalse(SunRing.inGap(SunRing.bearing(10, -10), gap, 3), "45 degrees off the back, full mane");
        assertTrue(SunRing.inGap(SunRing.bearing(4, -10), gap, 0), "22 degrees off the back, bare mane");
    }

    @Test
    void bearingsAreMinecraftYaw() {
        assertEquals(0.0, SunRing.bearing(0, 1), EPS);
        assertEquals(90.0, SunRing.bearing(-1, 0), EPS);
        assertEquals(-90.0, SunRing.bearing(1, 0), EPS);
    }
}
