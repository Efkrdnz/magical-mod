package com.efkrdnz.magical.beast.owl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChillTest {
    private static final double EPS = 1e-9;

    @Test
    void watchedAndStillItFreezes() {
        Chill chill = new Chill();
        for (int i = 0; i < 50; i++) {
            chill.tick(0.0, true, 1.0 / 50, 1.0);
        }
        assertTrue(chill.frozen());
        assertEquals(50, chill.stillTicks());
    }

    @Test
    void movingThawsItInASecond() {
        Chill chill = new Chill();
        chill.set(1.0);
        for (int i = 0; i < 10; i++) {
            chill.tick(0.2, true, 1.0 / 50, 1.0);
        }
        assertEquals(0.5, chill.value(), EPS);
        assertEquals(0, chill.stillTicks());
        for (int i = 0; i < 10; i++) {
            chill.tick(0.2, true, 1.0 / 50, 1.0);
        }
        assertEquals(0.0, chill.value(), EPS);
    }

    @Test
    void outOfSightItFadesSlowly() {
        Chill chill = new Chill();
        chill.set(0.5);
        chill.tick(0.0, false, 1.0 / 50, 1.0);
        assertEquals(0.5 - Chill.FADE_RATE, chill.value(), EPS);
    }

    @Test
    void aFeralsGazeStopsAtItsCap() {
        Chill chill = new Chill();
        for (int i = 0; i < 500; i++) {
            chill.tick(0.0, true, 1.0 / 50, 0.6);
        }
        assertEquals(0.6, chill.value(), EPS);
        assertFalse(chill.frozen());
        chill.add(0.5, 0.6);
        assertEquals(0.6, chill.value(), EPS);
    }

    @Test
    void aSlowedBodyStillThawsByMoving() {
        // Frozen, a walking player keeps a tenth of its 0.2 blocks a tick: that is moving.
        assertFalse(Chill.isStill(0.02));
        assertTrue(Chill.isStill(0.0));
    }
}
