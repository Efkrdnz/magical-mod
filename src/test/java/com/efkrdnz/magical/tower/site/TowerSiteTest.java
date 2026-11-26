package com.efkrdnz.magical.tower.site;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TowerSiteTest {
    /** The tower as built: 212..318 x -63..320 x 107..213, the builder's spawn at 265 -62 97. */
    private static final TowerSite BUILT = new TowerSite(107, 384, 107, 265 - 212, -62 - -63, 97 - 107);

    @Test
    void anOddBoxPutsItsMiddleColumnOnTheAxis() {
        assertEquals(-53, BUILT.minX());
        assertEquals(-53, BUILT.minZ());
        assertEquals(0, BUILT.minX() + 53);
    }

    @Test
    void anEvenBoxLeansHalfABlockWest() {
        TowerSite even = new TowerSite(10, 4, 10, 0, 0, 0);
        assertEquals(-5, even.minX());
        assertEquals(-5, even.minZ());
    }

    @Test
    void theFloorReplacesTheTopBlockOfTheGround() {
        assertEquals(70, BUILT.floorY(70, 63, -64, 511));
    }

    @Test
    void aTowerOverTheSeaStandsClearOfTheWaves() {
        assertEquals(63, BUILT.floorY(62, 63, -64, 511));
    }

    @Test
    void aTowerThatWouldRunOutOfTheWorldIsLoweredUntilItsCrownFits() {
        int floor = BUILT.floorY(200, 63, -64, 511);
        assertEquals(128, floor);
        assertEquals(511, floor + BUILT.height() - 1);
    }

    @Test
    void theFloorNeverGoesUnderTheWorld() {
        assertEquals(-64, BUILT.floorY(-200, -200, -64, 511));
    }

    @Test
    void theSpawnKeepsTheBuildersOffsetFromTheBox() {
        assertArrayEquals(new int[] {0, 71, -63}, BUILT.spawn(70));
    }

    @Test
    void aSiteNeedsABox() {
        assertThrows(IllegalArgumentException.class, () -> new TowerSite(0, 4, 4, 0, 0, 0));
    }
}
