package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class PinPoseTest {
    private static final Vec3 FROM = new Vec3(0.0D, 2.0D, 0.0D);
    private static final Vec3 MIDDLE = new Vec3(6.0D, 1.5D, 2.0D);
    private static final int OUT = PinPose.IN + PinPose.STAYS;

    private static PinPose at(int index, int count, double t) {
        return PinPose.of(index, count, FROM, MIDDLE, 0.8D, 2.6D, t, OUT);
    }

    @Test
    void nothingOfOneJumps() {
        for (int count : new int[] {1, 5, 12, 16}) {
            for (int i = 0; i < count; i++) {
                Vec3 last = at(i, count, 0.0D).at();
                for (double t = 0.05D; t < OUT + PinPose.COMES_OUT + PinPose.GONE; t += 0.05D) {
                    Vec3 now = at(i, count, t).at();
                    assertTrue(now.distanceTo(last) < 0.45D, count + " swords, " + i + " jumps " + now.distanceTo(last) + " at " + t);
                    last = now;
                }
            }
        }
    }

    @Test
    void theyPointInFromEverySideAndGoThrough() {
        for (int i = 0; i < 12; i++) {
            PinPose hung = at(i, 12, PinPose.COMES + 5);
            assertTrue(hung.blade().dot(MIDDLE.subtract(hung.at()).normalize()) > 0.99D, "points past it");
            assertTrue(hung.at().distanceTo(MIDDLE) > 3.4D, "in before its time");
            PinPose in = at(i, 12, PinPose.IN + 1.0D);
            assertTrue(in.at().add(in.blade().scale(2.6D)).subtract(MIDDLE).dot(in.blade()) > 0.0D, "does not reach its middle");
            assertEquals(1.0D, in.blade().length(), 1.0E-6);
        }
    }

    @Test
    void noTwoComeFromTheSameSide() {
        for (int count = 2; count <= 16; count++) {
            for (int i = 0; i < count; i++) {
                for (int j = 0; j < i; j++) {
                    assertTrue(PinPose.way(i, count).dot(PinPose.way(j, count)) < 0.94D, count + " swords: " + i + " and " + j);
                }
            }
        }
    }

    @Test
    void whatIsDrawnIsWorthWhatItWasDrawnFrom() {
        assertTrue(DrawnTrait.hit(20.0D) > 7.0D && DrawnTrait.hit(20.0D) < 8.0D);
        assertTrue(DrawnTrait.hit(100.0D) > DrawnTrait.hit(20.0D));
        assertEquals(6.0D, DrawnTrait.taken(20.0D, false), 1.0E-9);
        assertEquals(3.0D, DrawnTrait.taken(20.0D, true), 1.0E-9);
        assertEquals(DrawnTrait.MOST, DrawnTrait.taken(5000.0D, false), 1.0E-9);
        assertSame(DrawnTrait.PLAIN, DrawnTrait.byOrdinal(99));
        assertSame(DrawnTrait.CREEPER, DrawnTrait.byOrdinal(DrawnTrait.CREEPER.ordinal()));
    }

    @Test
    void whatIsPulledAtComesOutWhenItIsFree() {
        assertTrue(PullPoint.of(0.0D).out() > 0.5D && PullPoint.of(0.0D).closed() == 0.0D, "it begins in it");
        assertTrue(PullPoint.of(PullPoint.IN).out() < 0.0D, "it never goes in");
        assertEquals(1.0D, PullPoint.of(PullPoint.HAS).closed(), 1.0E-9);
        double last = PullPoint.of(PullPoint.HAS).out();
        assertTrue(PullPoint.of(PullPoint.FREE - 0.01D).out() < 0.4D, "it is out before it is free");
        assertTrue(PullPoint.of(PullPoint.CLEAR).out() > 1.0D, "free, its point is still in");
        for (double t = PullPoint.HAS; t < PullPoint.HOME; t += 0.1D) {
            double out = PullPoint.of(t).out();
            assertTrue(Math.abs(out - last) < 0.2D, "it jumps at " + t);
            last = out;
        }
        assertEquals(0.0D, PullPoint.over(PullPoint.CLEAR), 1.0E-9);
        assertEquals(1.0D, PullPoint.over(PullPoint.HOME), 1.0E-9);
    }
}
