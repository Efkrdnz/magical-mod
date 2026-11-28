package com.efkrdnz.magical.beast.owl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GazeTest {
    private static final double EPS = 1e-9;

    @Test
    void theHeadTurnsTheShortWayRoundAtItsRate() {
        assertEquals(170.0, Gaze.turn(170.0, -170.0, 0.0), EPS);
        assertEquals(175.0, Gaze.turn(170.0, -170.0, 5.0), EPS);
        assertEquals(-170.0, Gaze.turn(170.0, -170.0, 30.0), EPS);
        assertEquals(10.0, Gaze.turn(0.0, 90.0, 10.0), EPS);
    }

    @Test
    void theHeadStaysWithinItsReachOfTheBody() {
        assertEquals(135.0, Gaze.clampToBody(170.0, 0.0, 135.0), EPS);
        assertEquals(-135.0, Gaze.clampToBody(-150.0, 0.0, 135.0), EPS);
        assertEquals(90.0, Gaze.clampToBody(90.0, 0.0, 135.0), EPS);
    }

    @Test
    void aBearingIsMinecraftsYaw() {
        assertEquals(0.0, Gaze.bearing(0, 1), EPS);
        assertEquals(90.0, Gaze.bearing(-1, 0), EPS);
        assertEquals(-90.0, Gaze.bearing(1, 0), EPS);
    }

    @Test
    void theConeWrapsAcrossTheBackOfTheCompass() {
        assertTrue(Gaze.inCone(175.0, -175.0, 30.0));
        assertFalse(Gaze.inCone(0.0, 45.0, 30.0));
        assertTrue(Gaze.inCone(0.0, -30.0, 30.0));
    }
}
