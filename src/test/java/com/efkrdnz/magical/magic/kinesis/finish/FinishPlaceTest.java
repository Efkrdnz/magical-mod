package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Where a held body is, off the eyes of whoever holds it. */
class FinishPlaceTest {
    private static final double WIDTH = 0.6D;
    private static final double HEIGHT = 1.95D;
    private static final FinishPlace.Spot RIGHT = FinishPlace.Spot.beside(WIDTH, HEIGHT, 1);

    @Test
    void itIsBeforeTheWielderAndToTheSideOfTheHandThatStruck() {
        Vec3 right = FinishPlace.offset(RIGHT, 0.0F, 0.0F);
        Vec3 left = FinishPlace.offset(FinishPlace.Spot.beside(WIDTH, HEIGHT, -1), 0.0F, 0.0F);
        assertTrue(right.z > 1.5D && right.x < -0.8D, "facing +z the right is -x, not " + right);
        assertEquals(right.x, -left.x, 1.0E-5D);
        assertEquals(right.z, left.z, 1.0E-5D);
        assertTrue(right.y < 0.0D, "it is held under the eyes");
    }

    @Test
    void itGoesWithTheLook() {
        for (float yaw : new float[] {35.0F, 170.0F, -90.0F}) {
            Vec3 at = FinishPlace.offset(RIGHT, yaw, 0.0F);
            Vec3 still = FinishPlace.offset(RIGHT, 0.0F, 0.0F);
            assertEquals(still.length(), at.length(), 1.0E-5D);
            assertEquals(still.z, at.dot(ReadyPose.ahead(yaw)), 1.0E-5D);
            assertEquals(-still.x, at.dot(ReadyPose.right(yaw)), 1.0E-5D);
        }
        assertTrue(FinishPlace.offset(RIGHT, 0.0F, -30.0F).y > FinishPlace.offset(RIGHT, 0.0F, 0.0F).y + 0.5D);
        assertEquals(FinishPlace.offset(RIGHT, 0.0F, 55.0F), FinishPlace.offset(RIGHT, 0.0F, 90.0F), "nothing is held under the feet");
    }

    @Test
    void theStageIsSquareOnToTheEyes() {
        for (int side : new int[] {1, -1}) {
            FinishPlace.Spot spot = FinishPlace.Spot.beside(WIDTH, HEIGHT, side);
            Vec3 at = FinishPlace.offset(spot, 40.0F, 0.0F);
            Vec3 flat = new Vec3(at.x, 0.0D, at.z).normalize();
            assertEquals(1.0D, flat.dot(ReadyPose.ahead(FinishPlace.stageYaw(spot, 40.0F))), 1.0E-6D);
        }
    }

    @Test
    void severalAreFannedOutBeforeTheWielder() {
        for (int count : new int[] {2, 3, 8}) {
            List<FinishPlace.Spot> spots = fan(count, WIDTH, HEIGHT);
            float before = -90.0F;
            for (int i = 0; i < count; i++) {
                FinishPlace.Spot spot = spots.get(i);
                assertTrue(spot.angle() > before && Math.abs(spot.angle()) < 48.0F, count + " are not in a fan: " + spot);
                if (i > 0) {
                    Vec3 apart = FinishPlace.offset(spot, 0.0F, 0.0F).subtract(FinishPlace.offset(spots.get(i - 1), 0.0F, 0.0F));
                    assertTrue(apart.length() > WIDTH + 0.6D, count + " are too near: " + apart.length());
                }
                before = spot.angle();
            }
            assertEquals(-spots.getFirst().angle(), before, 1.0E-4F);
        }
    }

    @Test
    void aSmallOneTakesLessOfTheFanThanABigOne() {
        List<FinishPlace.Spot> spots = FinishPlace.Spot.fanned(new double[] {0.4D, 0.4D, 1.4D, 1.4D}, new double[] {0.5D, 0.5D, 0.9D, 0.9D});
        assertTrue(spots.get(1).angle() - spots.get(0).angle() < spots.get(3).angle() - spots.get(2).angle() - 3.0F, "" + spots);
        assertTrue(spots.getFirst().distance() < 4.5F, "four of them are further than they need be: " + spots);
    }

    private static List<FinishPlace.Spot> fan(int count, double width, double height) {
        double[] widths = new double[count];
        double[] heights = new double[count];
        Arrays.fill(widths, width);
        Arrays.fill(heights, height);
        return FinishPlace.Spot.fanned(widths, heights);
    }

    @Test
    void aBigBodyIsHeldFurtherOff() {
        assertTrue(FinishPlace.offset(FinishPlace.Spot.beside(4.0D, 4.0D, 1), 0.0F, 0.0F).z > FinishPlace.offset(RIGHT, 0.0F, 0.0F).z + 1.0D);
        assertTrue(FinishPlace.offset(FinishPlace.Spot.beside(40.0D, 40.0D, 1), 0.0F, 0.0F).length() < 11.0D);
        assertTrue(fan(8, 40.0D, 40.0D).getLast().distance() < 11.0F);
    }

    @Test
    void itsFeetAreNeverUnderTheWielders() {
        Vec3 eye = new Vec3(0.0D, 65.62D, 0.0D);
        Vec3 down = FinishPlace.offset(RIGHT, 0.0F, 55.0F);
        assertEquals(64.1D, FinishPlace.feet(eye, down, 1.0D, HEIGHT, 64.0D).y, 1.0E-9D);
        Vec3 half = FinishPlace.feet(eye, down, 0.5D, HEIGHT, 64.0D);
        assertEquals(down.x * 0.5D, half.x, 1.0E-9D);
    }
}
