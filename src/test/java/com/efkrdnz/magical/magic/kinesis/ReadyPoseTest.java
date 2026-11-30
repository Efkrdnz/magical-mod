package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Where the ready hands stand, and the stances a rung has. */
class ReadyPoseTest {
    private static final Vec3 FEET = new Vec3(10.0D, 64.0D, -3.0D);

    @Test
    void yawZeroLooksDownPlusZWithTheRightHandOnMinusX() {
        assertEquals(1.0D, ReadyPose.ahead(0.0F).z, 1.0E-6D);
        assertEquals(-1.0D, ReadyPose.right(0.0F).x, 1.0E-6D);
        assertTrue(ReadyPose.post(FEET, 1.8D, 0.0F, true).x < FEET.x);
        assertTrue(ReadyPose.post(FEET, 1.8D, 0.0F, false).x > FEET.x);
        assertTrue(ReadyPose.onRight(FEET, 0.0F, FEET.add(-3.0D, 0.0D, 1.0D)));
    }

    @Test
    void theTwoPostsMirrorAndClearTheBodyAtEveryYaw() {
        for (float yaw = -180.0F; yaw < 180.0F; yaw += 15.0F) {
            Vec3 right = ReadyPose.post(FEET, 1.8D, yaw, true);
            Vec3 left = ReadyPose.post(FEET, 1.8D, yaw, false);
            Vec3 middle = right.add(left).scale(0.5D).subtract(FEET);
            assertEquals(0.0D, middle.dot(ReadyPose.right(yaw)), 1.0E-6D);
            assertTrue(Math.hypot(right.x - FEET.x, right.z - FEET.z) > 0.8D, "a hand stands in the body");
            assertEquals(right.y, left.y, 1.0E-9D);
        }
    }

    @Test
    void inTheOwnViewTheyAreLowAtTheEdges() {
        Vec3 eye = new Vec3(0.0D, 70.0D, 0.0D);
        for (float pitch : new float[] {-80.0F, -20.0F, 0.0F, 45.0F, 80.0F}) {
            Vec3 look = ReadyPose.look(30.0F, pitch);
            for (boolean right : new boolean[] {true, false}) {
                Vec3 to = ReadyPose.ownPost(eye, 30.0F, pitch, right).subtract(eye);
                double ahead = to.dot(look);
                double side = to.dot(ReadyPose.right(30.0F));
                double up = to.dot(ReadyPose.right(30.0F).cross(look));
                assertTrue(ahead > 1.0D, "the hand is at the lens");
                assertTrue(right ? side > 0.0D : side < 0.0D);
                assertTrue(up < 0.0D, "pitch " + pitch + " puts the hand " + up);
                // on screen at the vanilla field of view, and clear of the middle
                assertTrue(Math.abs(side / ahead) > 0.4D && Math.abs(side / ahead) < 1.2D);
            }
        }
    }

    @Test
    void aWallPullsTheHandInAndOpenAirLeavesIt() {
        Vec3 shoulder = new Vec3(0.0D, 1.3D, 0.0D);
        Vec3 post = new Vec3(1.0D, 1.3D, 0.0D);
        assertEquals(post, ReadyPose.pulledIn(shoulder, post, 5.0D));
        assertEquals(0.5D - ReadyPose.CLEARANCE, ReadyPose.pulledIn(shoulder, post, 0.5D).x, 1.0E-6D);
        assertEquals(0.0D, ReadyPose.pulledIn(shoulder, post, 0.0D).x, 1.0E-6D);
    }

    @Test
    void aHandGoesOutToMeetWhatComes() {
        Vec3 met = ReadyPose.meeting(FEET, FEET.add(0.0D, 0.0D, 12.0D));
        assertEquals(ReadyPose.REACH, met.distanceTo(FEET), 1.0E-6D);
        assertEquals(ReadyPose.REACH, ReadyPose.meeting(FEET, FEET).distanceTo(FEET), 1.0E-6D);
    }

    @Test
    void everyStanceHasAPoseOfItsOwn() {
        Set<ReadyPose> poses = new HashSet<>();
        for (HandStance stance : HandStance.values()) {
            assertTrue(poses.add(ReadyPose.of(stance, ReadyPose.look(0.0F, 0.0F), 0.0F, true)));
            assertNotEquals(ReadyPose.of(stance, ReadyPose.look(0.0F, 0.0F), 0.0F, true),
                    ReadyPose.of(stance, ReadyPose.look(0.0F, 0.0F), 0.0F, false));
        }
    }

    @Test
    void aRungHasItsStancesAndASavedOneItDoesNotHaveIsTheFirst() {
        assertEquals(List.of(HandStance.BRAWL), HandStance.known(HandBonds.of(1)));
        assertEquals(List.of(HandStance.BRAWL, HandStance.GUARD), HandStance.known(HandBonds.of(2)));
        assertEquals(HandStance.BRAWL, HandStance.pick("GUARD", HandBonds.of(1)));
        assertNull(HandStance.pick("BRAWL", HandBonds.of(-1)));
        // A save that still names the removed Sky stance stands in Guard.
        assertEquals(HandStance.GUARD, HandStance.pick("SKY", HandBonds.of(2)));
        assertEquals(HandStance.BRAWL, HandStance.pick("BRAWL", HandBonds.of(4)));
        assertEquals(HandStance.GUARD, HandStance.pick("REACH", HandBonds.of(4)));
        assertEquals(HandStance.GUARD, HandStance.pick("", HandBonds.of(4)));
        assertNull(HandStance.byOrdinal(-1));
        assertNull(HandStance.byOrdinal(40));
        for (HandStance stance : HandStance.values()) {
            assertEquals(stance, HandStance.byOrdinal(stance.ordinal()));
        }
    }
}
