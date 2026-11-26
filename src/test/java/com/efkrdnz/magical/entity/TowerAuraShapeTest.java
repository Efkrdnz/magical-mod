package com.efkrdnz.magical.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The aura's silhouette, measured on the tower it was asked for: 55 at the foot, 22 at the crown. */
class TowerAuraShapeTest {
    private static final float FOOT = 55.0F;
    private static final float CROWN = 22.0F;

    @Test
    void theShellStartsAtItsRadiusAndEndsAtItsFinalRadius() {
        assertEquals(FOOT, TowerAuraShape.radiusAt(FOOT, CROWN, 0.0F), 1.0E-4F);
        assertEquals(CROWN, TowerAuraShape.radiusAt(FOOT, CROWN, 1.0F), 1.0E-4F);
        assertEquals((FOOT + CROWN) / 2.0F, TowerAuraShape.radiusAt(FOOT, CROWN, 0.5F), 1.0E-4F, "it is halfway at half height");
    }

    @Test
    void itBendsWithoutEverBulgingOrStepping() {
        float previous = TowerAuraShape.radiusAt(FOOT, CROWN, 0.0F);
        for (int i = 1; i <= 371; i++) {
            float r = TowerAuraShape.radiusAt(FOOT, CROWN, i / 371.0F);
            assertTrue(r <= previous + 1.0E-4F, "never widens on the way up, at block " + i);
            assertTrue(previous - r < 0.25F, "no step over a fifth of a block between blocks, at block " + i);
            assertTrue(r >= CROWN - 1.0E-4F && r <= FOOT + 1.0E-4F, "inside its two radii, at block " + i);
            previous = r;
        }
        // A bend, not a cone: it leaves the foot and meets the crown upright.
        float nearFoot = FOOT - TowerAuraShape.radiusAt(FOOT, CROWN, 0.02F);
        float nearCrown = TowerAuraShape.radiusAt(FOOT, CROWN, 0.98F) - CROWN;
        float cone = (FOOT - CROWN) * 0.02F;
        assertTrue(nearFoot < cone * 0.2F && nearCrown < cone * 0.2F);
    }

    @Test
    void aStraightAuraStaysStraightAndAWideningOneIsCulledAtItsCrown() {
        for (int i = 0; i <= 10; i++) {
            assertEquals(26.0F, TowerAuraShape.radiusAt(26.0F, 26.0F, i / 10.0F), 1.0E-4F);
        }
        assertEquals(FOOT, TowerAuraShape.widest(FOOT, CROWN));
        assertEquals(80.0F, TowerAuraShape.widest(30.0F, 80.0F));
        assertEquals(CROWN, TowerAuraShape.radiusAt(FOOT, CROWN, 2.0F), 1.0E-4F, "past the crown it holds");
    }
}
