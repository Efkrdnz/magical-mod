package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class PuppetryTest {
    @Test
    void aPuppetWalksHalfAgainItsOwnPaceAndNeverPastWhereItGoes() {
        Vec3 step = Puppetry.walk(Vec3.ZERO, new Vec3(10.0D, 3.0D, 0.0D), 0.2D);
        assertEquals(0.32D, step.x, 1.0E-9D);
        assertEquals(0.0D, step.y, 1.0E-9D, "it walks; it does not fly up to what it is walked to");
        assertEquals(0.1D, Puppetry.walk(Vec3.ZERO, new Vec3(0.1D, 0.0D, 0.0D), 0.2D).x, 1.0E-9D);
        assertEquals(Vec3.ZERO, Puppetry.walk(Vec3.ZERO, Vec3.ZERO, 0.2D));
        assertEquals(Puppetry.LEAST_PACE * Puppetry.WORK_PACE, Puppetry.walk(Vec3.ZERO, new Vec3(0.0D, 0.0D, 5.0D), 0.0D).z, 1.0E-9D,
                "a body with no legs to speak of still goes");
    }

    @Test
    void aJerkGoesUpAndComesDownToWhereItWas() {
        assertEquals(0.0D, Puppetry.jerked(0));
        double top = 0.0D;
        for (int age = 1; age <= Puppetry.JERK_TICKS; age++) {
            top = Math.max(top, Puppetry.jerked(age));
        }
        assertEquals(Puppetry.JERK_UP, top, 1.0E-9D);
        assertEquals(Puppetry.JERK_UP, Puppetry.jerked(Puppetry.JERK_DOWN), 1.0E-9D, "the top is where it is thrown down from");
        assertEquals(0.0D, Puppetry.jerked(Puppetry.JERK_TICKS), 1.0E-9D);
        assertTrue(Puppetry.jerked(Puppetry.JERK_DOWN + 2) < Puppetry.jerked(Puppetry.JERK_DOWN + 1));
    }

    @Test
    void theLighterOfTwoKnottedIsDrawnTheFurther() {
        Vec3 one = Vec3.ZERO;
        Vec3 other = new Vec3(10.0D, 0.0D, 0.0D);
        assertEquals(Vec3.ZERO, Puppetry.drag(one, other, 12.0D, 20.0D, 20.0D), "slack is no pull");
        Vec3 light = Puppetry.drag(one, other, 6.0D, 10.0D, 30.0D);
        Vec3 heavy = Puppetry.drag(other, one, 6.0D, 30.0D, 10.0D);
        assertEquals(4.0D * Puppetry.DRAGS * 0.75D, light.x, 1.0E-9D);
        assertEquals(-4.0D * Puppetry.DRAGS * 0.25D, heavy.x, 1.0E-9D);
        assertEquals(1.0D, Puppetry.share(1.0D, 1.0D) + Puppetry.share(1.0D, 1.0D), 1.0E-9D);
    }

    @Test
    void whatHasNoBlowIsSwungByItsWeight() {
        assertEquals(4.0F, Puppetry.swung(0.0D), 1.0E-6F);
        assertEquals(5.0F, Puppetry.swung(8.0D), 1.0E-6F);
        assertTrue(Puppetry.swung(100.0D) > Puppetry.swung(20.0D));
    }

    @Test
    void nothingTooHeavyIsWorkedAndAPlayerIsLetGoSooner() {
        assertTrue(Puppetry.workable(Puppetry.MOST_HEALTH, false));
        assertFalse(Puppetry.workable(Puppetry.MOST_HEALTH + 1.0D, false));
        assertFalse(Puppetry.workable(10.0D, true));
        assertTrue(Puppetry.hangs(true) < Puppetry.hangs(false));
        assertTrue(Puppetry.knotted(true) < Puppetry.knotted(false));
        assertTrue(Puppetry.PLAYER_TICKS < Puppetry.PLAYER_AGAIN);
    }

    @Test
    void aBoulderIsABallOfAsManyCellsAsItHasBlocks() {
        for (int count : new int[] {1, 7, 27, 100, 320}) {
            List<int[]> cells = BoulderCells.of(count);
            assertEquals(count, cells.size());
            Set<String> seen = new HashSet<>();
            double far = 0.0D;
            for (int[] cell : cells) {
                assertTrue(seen.add(cell[0] + "," + cell[1] + "," + cell[2]), "two blocks in one cell");
                far = Math.max(far, Math.sqrt(cell[0] * cell[0] + cell[1] * cell[1] + cell[2] * cell[2]));
            }
            // A ball of the same volume, and a cell to spare.
            assertTrue(far <= Math.cbrt(count * 3.0D / (4.0D * Math.PI)) + 1.5D, "a lump of " + count + " is no ball");
        }
        assertEquals(0, BoulderCells.of(1).getFirst()[0]);
        assertTrue(BoulderCells.scale(27, 2.0F) > 0.0F);
    }
}
