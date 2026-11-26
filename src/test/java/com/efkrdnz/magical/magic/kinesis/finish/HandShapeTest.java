package com.efkrdnz.magical.magic.kinesis.finish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class HandShapeTest {
    private static final Fingers STRAIGHT = new Fingers(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

    @Test
    void aStraightFingerEndsItsOwnLengthUpFromItsKnuckle() {
        for (int finger = 0; finger < HandShape.FINGERS; finger++) {
            Vec3 tip = HandShape.tip(finger, 1.0F, STRAIGHT, 1.0F);
            assertEquals(HandShape.FINGER_X[finger] / 16.0D, tip.x, 1.0E-6D);
            assertEquals((HandShape.KNUCKLE_Y + HandShape.NEAR_LENGTH[finger] + HandShape.TIP_LENGTH[finger]) / 16.0D, tip.y, 1.0E-6D);
            assertEquals(0.0D, tip.z, 1.0E-6D);
        }
    }

    @Test
    void aBentOneIsOnThePalmsSideAndTheLeftHandIsTheOtherWayRound() {
        for (int finger = 0; finger <= HandShape.THUMB; finger++) {
            Vec3 right = HandShape.tip(finger, 1.0F, Fingers.curl(0.6F), 0.6F);
            Vec3 left = HandShape.tip(finger, -1.0F, Fingers.curl(0.6F), 0.6F);
            assertTrue(right.z < -0.1D, "finger " + finger);
            assertEquals(right.x, -left.x, 1.0E-9D);
            assertEquals(right.y, left.y, 1.0E-9D);
        }
    }

    @Test
    void inTheWorldItIsWhereTheHandIsTurned() {
        Vec3 at = new Vec3(10.0D, 60.0D, -4.0D);
        Vec3 tip = HandShape.tip(1, true, STRAIGHT, at, new Vec3(0.0D, -1.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D), 2.0D);
        double up = (HandShape.KNUCKLE_Y + 9.0D) / 8.0D;
        assertEquals(at.z + up, tip.z, 0.02D, "its fingers point that way");
        assertEquals(at.y, tip.y, 0.02D);
    }

    @Test
    void oneFingerIsMovedAndTheOthersAreNot() {
        Fingers one = STRAIGHT.finger(2, Fingers.curl(1.0F), 1.0D);
        assertTrue(one.ring() > 1.0F && one.ringTip() > 1.0F);
        assertEquals(0.0F, one.index() + one.middle() + one.little() + one.thumb());
        assertEquals(new Fingers(1.0F, 2.0F, 3.0F, 4.0F, 5.0F, 6.0F, 7.0F).little(), 3.0F);
    }
}
