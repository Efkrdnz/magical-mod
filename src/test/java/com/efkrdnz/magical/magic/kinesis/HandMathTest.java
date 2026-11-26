package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class HandMathTest {

    private static double settle(double weight, int ticks) {
        Vec3 pos = Vec3.ZERO;
        Vec3 vel = Vec3.ZERO;
        Vec3 target = new Vec3(8.0D, 0.0D, 0.0D);
        for (int t = 0; t < ticks; t++) {
            vel = HandMath.spring(pos, vel, target, weight);
            pos = pos.add(vel);
        }
        return pos.distanceTo(target);
    }

    @Test
    void aHeldThingArrivesAndStays() {
        for (double weight : new double[] {1.0D, 2.0D, 4.0D}) {
            assertTrue(settle(weight, 120) < 0.05D, "weight " + weight + " is still " + settle(weight, 120) + " away");
        }
    }

    @Test
    void aHeavyThingLags() {
        assertTrue(settle(3.0D, 6) > settle(1.0D, 6) + 0.5D);
    }

    @Test
    void nothingIsCarriedFasterThanTheCap() {
        Vec3 v = HandMath.spring(Vec3.ZERO, Vec3.ZERO, new Vec3(500.0D, 0.0D, 0.0D), 1.0D);
        assertEquals(HandMath.MAX_CARRY, v.length(), 1.0E-9D);
    }

    @Test
    void weightGrowsWithSizeAndShrinksWithTheRung() {
        assertTrue(HandMath.weight(8.0D, 0) > HandMath.weight(0.7D, 0));
        assertTrue(HandMath.weight(8.0D, 3) < HandMath.weight(8.0D, 0));
        assertEquals(1.0D, HandMath.weight(0.0D, 4), 1.0E-9D);
    }

    @Test
    void turnIsTheLargestStepAndCrossesDueSouth() {
        assertEquals(0.0F, HandMath.turn(List.of(new float[] {10.0F, 0.0F}, new float[] {10.0F, 0.0F})));
        assertEquals(4.0F, HandMath.turn(List.of(new float[] {178.0F, 0.0F}, new float[] {-178.0F, 0.0F})), 1.0E-4F);
        assertEquals(5.0F, HandMath.turn(List.of(new float[] {0.0F, 0.0F}, new float[] {3.0F, 4.0F}, new float[] {3.0F, 4.0F})), 1.0E-4F);
    }

    @Test
    void aThrowNeverLeavesFasterThanItsRung() {
        Vec3 look = new Vec3(0.0D, 0.0D, 1.0D);
        for (int rung = 0; rung < KinesisLadder.RUNGS; rung++) {
            Vec3 v = HandMath.thrown(new Vec3(0.0D, 0.0D, 9.0D), look, rung, 1.0D);
            assertEquals(HandMath.throwCap(rung) / 20.0D, v.length(), 1.0E-9D);
            assertTrue(HandMath.thrown(Vec3.ZERO, look, rung, 1.0D).z > 0.0D);
            assertTrue(rung == 0 || HandMath.throwCap(rung) > HandMath.throwCap(rung - 1));
        }
    }

    @Test
    void aSlowCollisionIsFreeAndAFastOneIsPaidByTheSpeedLost() {
        assertEquals(0.0F, HandMath.impact(HandMath.SAFE_SPEED, 1.0F));
        assertEquals(6.8F, HandMath.impact(24.0D, 1.0F), 1.0E-4F);
        assertEquals(21.2F, HandMath.impact(60.0D, 1.0F), 1.0E-4F);
        assertEquals(13.6F, HandMath.impact(24.0D, 2.0F), 1.0E-4F);
    }

    @Test
    void theGroundGrowsToWhatTheRungHolds() {
        assertEquals(0, HandMath.grown(0, 200, true));
        assertEquals(1, HandMath.grown(1, 200, true));
        assertEquals(1, HandMath.grown(2, 0, true));
        assertEquals(HandMath.CLUMP, HandMath.grown(2, 200, true));
        assertEquals(HandMath.CLUMP, HandMath.grown(3, 200, false), "an unpaid Uproot stops at a clump");
        assertEquals(HandMath.MASS, HandMath.grown(3, 200, true));
        int last = 0;
        for (int t = 0; t < 100; t++) {
            int now = HandMath.grown(4, t, true);
            assertTrue(now >= last, "shrank at " + t);
            last = now;
        }
    }

    @Test
    void oneHeldThingHangsOnTheGazeAndManyNeverShareAPlace() {
        assertEquals(0.0D, HandMath.slot(0, 1, 1.0D)[0]);
        for (int n = 2; n <= 24; n++) {
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    double[] a = HandMath.slot(i, n, 1.0D);
                    double[] b = HandMath.slot(j, n, 1.0D);
                    assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) > 0.8D, n + " held: " + i + " and " + j + " touch");
                }
            }
        }
    }
}
