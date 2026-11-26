package com.efkrdnz.magical.magic.kinesis.soul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class PullPoseTest {
    private static final Vec3 POST = new Vec3(1.0D, 0.0D, 1.0D);
    private static final Vec3 CHEST = new Vec3(0.0D, 0.0D, 8.0D);
    private static final double REST = 0.5D;
    private static final float EDGE = 1.0E-3F;

    @Test
    void nothingJumps() {
        for (float edge : new float[] {1.8F, PullPose.IN, PullPose.CLOSED}) {
            Vec3 before = PullPose.reach(edge - EDGE, POST, CHEST, REST).at();
            Vec3 after = PullPose.reach(edge + EDGE, POST, CHEST, REST).at();
            assertTrue(before.distanceTo(after) < 0.05D, "a jump at " + edge);
        }
        for (float edge : new float[] {PullPose.IN, PullPose.IN + 2.0F}) {
            assertTrue(PullPose.miss(edge - EDGE, POST, CHEST, REST).at().distanceTo(PullPose.miss(edge + EDGE, POST, CHEST, REST).at()) < 0.05D);
        }
    }

    @Test
    void theFingersAreInWhenItSaysSo() {
        PullPose in = PullPose.reach(PullPose.IN, POST, CHEST, REST);
        double reach = in.at().distanceTo(CHEST);
        assertTrue(reach < 0.5D * in.scale(), "the palm is " + reach + " short of the chest");
        assertTrue(in.joints().closed() < PullPose.reach(PullPose.CLOSED, POST, CHEST, REST).joints().closed());
    }

    @Test
    void itStartsAndEndsAtItsPost() {
        assertEquals(0.0D, PullPose.reach(0.0F, POST, CHEST, REST).at().distanceTo(POST), 1.0E-6D);
        assertEquals(0.0D, PullPose.letGo(20.0F, POST, CHEST, REST).at().distanceTo(POST), 1.0E-6D);
        assertEquals(0.0D, PullPose.miss(20.0F, POST, CHEST, REST).at().distanceTo(POST), 1.0E-6D);
        assertEquals(1.0D, PullPose.letGo(20.0F, POST, CHEST, REST).home(), 1.0E-6D);
        assertTrue(PullPose.isHome(12.0F));
    }

    @Test
    void aHandOnItsOwnPostIsNotNothing() {
        PullPose pose = PullPose.reach(3.0F, POST, POST, REST);
        assertTrue(Double.isFinite(pose.at().x) && pose.palm().length() > 0.9D);
    }
}
