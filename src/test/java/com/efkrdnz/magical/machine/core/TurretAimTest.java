package com.efkrdnz.magical.machine.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurretAimTest {
    private static final float EPS = 1.0E-3F;

    @Test
    void anglesWrapIntoMinusToPlusHalfATurn() {
        assertEquals(-170.0F, TurretAim.wrap(190.0F), EPS);
        assertEquals(170.0F, TurretAim.wrap(-190.0F), EPS);
        assertEquals(0.0F, TurretAim.wrap(720.0F), EPS);
        assertEquals(-180.0F, TurretAim.wrap(180.0F), EPS);
    }

    @Test
    void towardFollowsMinecraftAngles() {
        assertEquals(0.0F, TurretAim.toward(0, 0, 1).yaw(), EPS, "south");
        assertEquals(90.0F, TurretAim.toward(-1, 0, 0).yaw(), EPS, "west");
        assertEquals(-90.0F, TurretAim.toward(1, 0, 0).yaw(), EPS, "east");
        assertEquals(45.0F, TurretAim.toward(0, -1, 1).pitch(), EPS, "down is positive");
        TurretAim none = TurretAim.toward(0, 0, 0);
        assertEquals(0.0F, none.yaw(), EPS);
        assertEquals(0.0F, none.pitch(), EPS);
    }

    @Test
    void itCannotLookStraightUpOrDown() {
        assertEquals(TurretAim.HIGHEST, TurretAim.toward(0, 1, 0).pitch(), EPS);
        assertEquals(TurretAim.LOWEST, TurretAim.toward(0, -1, 0).pitch(), EPS);
    }

    @Test
    void itTurnsTheShortWayAtItsRate() {
        TurretAim from = new TurretAim(170.0F, 0.0F);
        TurretAim want = new TurretAim(-170.0F, 30.0F);
        TurretAim next = from.toward(want, TurretAim.TURN_A_TICK);
        assertEquals(-178.0F, next.yaw(), EPS, "across the seam, not round the long way");
        assertEquals(TurretAim.TURN_A_TICK, next.pitch(), EPS);
        assertFalse(from.on(want));
        TurretAim settled = next.toward(want, TurretAim.TURN_A_TICK).toward(want, TurretAim.TURN_A_TICK);
        assertTrue(settled.on(want));
        assertEquals(0.0F, settled.off(want), EPS);
    }

    @Test
    void itsLookIsTheWayItWasAimed() {
        double[] way = {3.0D, -1.0D, -2.0D};
        double length = Math.sqrt(14.0D);
        double[] look = TurretAim.toward(way[0], way[1], way[2]).look();
        for (int i = 0; i < 3; i++) {
            assertEquals(way[i] / length, look[i], 1.0E-4D);
        }
    }
}
