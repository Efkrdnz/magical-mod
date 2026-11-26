package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class StrandTest {
    private static final Vec3 LOOK = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Vec3 RIGHT = new Vec3(-1.0D, 0.0D, 0.0D);

    @Test
    void theLighterEndComes() {
        assertFalse(Strand.drawsWielder(20.0D, false));
        assertFalse(Strand.drawsWielder(100.0D, false), "an iron golem is a body like another");
        assertTrue(Strand.drawsWielder(101.0D, false));
        assertTrue(Strand.drawsWielder(20.0D, true));
    }

    @Test
    void aBodyIsFreeInsideItsStringAndBroughtUpShortAtTheEndOfIt() {
        Vec3 off = new Vec3(5.0D, 0.0D, 0.0D);
        Vec3 walk = new Vec3(0.2D, 0.0D, 0.1D);
        assertSame(walk, Strand.kept(walk, off, 10.0D, Strand.DRAWS));
        Vec3 run = new Vec3(0.5D, 0.0D, 0.0D);
        Vec3 held = Strand.kept(run, new Vec3(9.9D, 0.0D, 0.0D), 10.0D, Strand.DRAWS);
        assertEquals(0.1D, held.x, 1.0E-9D);
        Vec3 along = Strand.kept(new Vec3(0.0D, 0.0D, 0.4D), new Vec3(10.0D, 0.0D, 0.0D), 10.0D, Strand.DRAWS);
        assertEquals(0.4D, along.z, 0.01D, "it may go round");
        assertTrue(new Vec3(10.0D, 0.0D, 0.0D).add(along).length() <= 10.0D + 1.0E-9D);
    }

    @Test
    void reeledInItComesAndNeverFasterThanItMay() {
        Vec3 off = new Vec3(0.0D, 0.0D, 20.0D);
        for (int i = 0; i < 60; i++) {
            Vec3 motion = Strand.kept(Vec3.ZERO, off, 4.0D, Strand.DRAWS);
            assertTrue(motion.length() <= Strand.DRAWS + 1.0E-9D);
            off = off.add(motion);
        }
        assertEquals(4.0D, off.length(), 0.2D);
    }

    @Test
    void aSwingComesRoundAgain() {
        // As vanilla moves a body: by its motion, and then less of it and down.
        Vec3 at = new Vec3(0.0D, -2.0D, 9.8D);
        Vec3 motion = Vec3.ZERO;
        double lowest = 0.0D;
        double back = -1.0E9D;
        for (int i = 0; i < 160; i++) {
            motion = Strand.kept(Strand.swung(motion), at, 10.0D, Strand.SWINGS);
            at = at.add(motion);
            motion = new Vec3(motion.x * 0.91D, (motion.y - 0.08D) * 0.98D, motion.z * 0.91D);
            lowest = Math.min(lowest, at.y);
            if (at.z < -1.0D) {
                back = Math.max(back, at.y);
            }
            assertTrue(at.length() < 10.6D, "it has come off its string");
        }
        assertTrue(lowest < -9.5D, "it does not go through the bottom: " + lowest);
        assertTrue(back > -7.0D, "it does not come up the other side: " + back);
    }

    @Test
    void itIsNeverLongerOrShorterThanItMayBe() {
        assertEquals(Strand.SHORTEST, Strand.length(0.5D));
        assertEquals(Strand.LONGEST, Strand.reeled(39.0D, 4));
        assertEquals(Strand.SHORTEST, Strand.reeled(3.0D, -2));
        assertEquals(12.0D, Strand.reeled(10.0D, 1));
    }

    @Test
    void tenHoldABodyFastAndAPlayerNever() {
        assertEquals(1.0D, Strand.pace(0, false));
        assertEquals(0.0D, Strand.pace(10, false), 1.0E-9D);
        assertEquals(0.25D, Strand.pace(10, true));
        assertEquals(0.7D, Strand.pace(3, true), 1.0E-9D);
    }

    @Test
    void theNextFingerIsTheFirstBareOneOrElseTheOldest() {
        assertEquals(0, Strand.finger(new long[] {-1L, -1L, -1L, -1L, -1L}));
        assertEquals(2, Strand.finger(new long[] {5L, 9L, -1L, 3L, -1L}));
        assertEquals(3, Strand.finger(new long[] {5L, 9L, 8L, 3L, 11L}));
    }

    @Test
    void aFanIsFiveWaysToItsOwnSideAndItsMiddleIsTheAim() {
        for (boolean right : new boolean[] {false, true}) {
            assertEquals(1.0D, Strand.fanned(LOOK, RIGHT, 1, right).dot(LOOK), 1.0E-9D);
            double last = -9.0D;
            for (int finger : new int[] {4, 0, 1, 2, 3}) {
                Vec3 way = Strand.fanned(LOOK, RIGHT, finger, right);
                assertEquals(1.0D, way.length(), 1.0E-9D);
                double out = way.dot(RIGHT) * (right ? 1.0D : -1.0D);
                assertTrue(out > last, "they cross");
                last = out;
            }
        }
    }
}
