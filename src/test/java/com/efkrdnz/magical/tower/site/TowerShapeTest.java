package com.efkrdnz.magical.tower.site;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.tower.site.TowerShape.Zone;
import org.junit.jupiter.api.Test;

class TowerShapeTest {
    private static final int SIZE = 31;
    private static final int HEIGHT = 20;
    private static final double MID = SIZE / 2.0D;

    /** A ring of wall from radius 9 to 12 on layers 1..15, a floor at 0, and a door three wide and five tall on its north side. */
    private static boolean ring(int x, int y, int z, boolean door) {
        if (y == 0) {
            return true;
        }
        if (y > 15) {
            return false;
        }
        double dx = x + 0.5D - MID;
        double dz = z + 0.5D - MID;
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r < 9.0D || r > 12.0D) {
            return false;
        }
        boolean doorway = door && y <= 5 && dz < 0 && Math.abs(dx) < 1.5D;
        return !doorway;
    }

    private static final TowerShape TOWER = TowerShape.measure((x, y, z) -> ring(x, y, z, true), SIZE, HEIGHT, SIZE, MID, -5.0D);

    @Test
    void theMiddleIsInside() {
        assertEquals(Zone.INSIDE, TOWER.zone(MID, 3.0D, MID));
        assertEquals(Zone.INSIDE, TOWER.zone(MID + 7.0D, 12.0D, MID));
    }

    @Test
    void theDoorwayFacingTheSpawnIsTheGate() {
        assertTrue(TOWER.hasGate());
        assertEquals(Zone.GATE, TOWER.zone(MID, 2.0D, MID - 10.5D));
    }

    @Test
    void theWallAndItsLedgeAreNotInside() {
        assertEquals(Zone.WALL, TOWER.zone(MID + 10.5D, 2.0D, MID));
        assertEquals(Zone.WALL, TOWER.zone(MID + 12.8D, 2.0D, MID));
        assertEquals(Zone.OUTSIDE, TOWER.zone(MID + 14.0D, 2.0D, MID));
    }

    @Test
    void aboveTheWallAndUnderTheFloorIsOutside() {
        assertEquals(Zone.OUTSIDE, TOWER.zone(MID, 17.0D, MID));
        assertEquals(Zone.OUTSIDE, TOWER.zone(MID, -1.0D, MID));
    }

    @Test
    void theDoorIsNoHigherThanItIs() {
        assertEquals(Zone.WALL, TOWER.zone(MID, 7.0D, MID - 10.5D));
    }

    @Test
    void aPathThroughTheDoorCrossesTheGateAndOneThroughTheWallDoesNot() {
        assertTrue(TOWER.crossesGate(MID, 2.0D, 1.0D, MID, 2.0D, MID));
        assertFalse(TOWER.crossesGate(SIZE - 1.0D, 2.0D, MID, MID, 2.0D, MID));
    }

    @Test
    void aTowerWithNoDoorTowardTheSpawnHasNoGate() {
        TowerShape sealed = TowerShape.measure((x, y, z) -> ring(x, y, z, false), SIZE, HEIGHT, SIZE, MID, -5.0D);
        assertFalse(sealed.hasGate());
        assertEquals(Zone.WALL, sealed.zone(MID, 2.0D, MID - 10.5D));
    }
}
