package com.efkrdnz.magical.tower.site;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AuraVolumeTest {
    /** The shipped aura's numbers: 55 at the anchor, 30 at the crown, 371 tall. */
    private static final AuraVolume AURA = new AuraVolume(0.5D, 64.0D, 0.5D, 55.0F, 30.0F, 371.0F);

    @Test
    void theShellIsTheRadiusAtEachHeight() {
        assertTrue(AURA.contains(0.5D + 54.9D, 64.5D, 0.5D, 0.0D));
        assertFalse(AURA.contains(0.5D + 55.1D, 64.5D, 0.5D, 0.0D));
        assertTrue(AURA.contains(0.5D, 64.0D + 370.0D, 0.5D + 29.9D, 0.0D));
        assertFalse(AURA.contains(0.5D, 64.0D + 370.0D, 0.5D + 31.0D, 0.0D));
    }

    @Test
    void nothingBelowTheAnchorOrAboveTheCrownIsInside() {
        assertFalse(AURA.contains(0.5D, 63.0D, 0.5D, 0.0D));
        assertFalse(AURA.contains(0.5D, 64.0D + 372.0D, 0.5D, 0.0D));
    }

    @Test
    void aBodyTouchesTheShellWithItsHalfWidth() {
        assertFalse(AURA.contains(0.5D + 55.4D, 70.0D, 0.5D, 0.0D));
        assertTrue(AURA.contains(0.5D + 55.4D, 70.0D, 0.5D, 0.5D));
    }

    @Test
    void aRayFromOutsideEndsWhereItMeetsTheShell() {
        // Straight in along +x from 100 blocks out, at a height where the radius is still 55.
        double t = AURA.entry(100.5D, 65.0D, 0.5D, 0.5D, 65.0D, 0.5D);
        double hitX = 100.5D + (0.5D - 100.5D) * t;
        assertEquals(0.5D + AURA.radiusAt(65.0D), hitX, 0.05D);
    }

    @Test
    void aRayThatPassesByNeverEnters() {
        assertEquals(-1.0D, AURA.entry(100.0D, 65.0D, 80.0D, -100.0D, 65.0D, 80.0D));
        assertEquals(-1.0D, AURA.entry(100.0D, 60.0D, 0.5D, -100.0D, 60.0D, 0.5D));
    }

    @Test
    void aRayThatStartsInsideEntersAtOnce() {
        assertEquals(0.0D, AURA.entry(0.5D, 70.0D, 0.5D, 200.0D, 70.0D, 0.5D));
    }

    @Test
    void aShortRayEndingShortOfTheShellNeverEnters() {
        assertEquals(-1.0D, AURA.entry(100.5D, 65.0D, 0.5D, 60.0D, 65.0D, 0.5D));
    }

    @Test
    void movedCarriesTheWholeVolume() {
        AuraVolume moved = AURA.moved(10.0D, -5.0D, 20.0D);
        assertTrue(moved.contains(10.5D, 60.0D, 20.5D, 0.0D));
        assertFalse(moved.contains(10.5D, 58.5D, 20.5D, 0.0D));
    }
}
