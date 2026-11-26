package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.finish.Fingers;
import com.efkrdnz.magical.magic.kinesis.puppet.PuppetPose.Load;
import com.efkrdnz.magical.magic.kinesis.puppet.PuppetPose.Stood;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class PuppetPoseTest {
    private static Stood stood(boolean right) {
        return new Stood(new Vec3(right ? 0.8D : -0.8D, -0.45D, 1.2D), new Vec3(0.0D, -1.0D, 0.0D), new Vec3(0.0D, 0.2D, 1.0D), 0.5D, 0);
    }

    @Test
    void everyActBeginsAndEndsWhereTheHandStands() {
        for (PuppetAct act : PuppetAct.values()) {
            for (boolean right : new boolean[] {false, true}) {
                Stood stood = stood(right);
                for (float t : new float[] {0.0F, act.ticks()}) {
                    // On the strings a hand stands worked: taking one up ends there, letting go begins there.
                    boolean worked = t == 0.0F ? act == PuppetAct.TUG || act == PuppetAct.SLACKEN || act == PuppetAct.JERK
                            : act == PuppetAct.WORK || act == PuppetAct.TUG;
                    if (worked) {
                        continue;
                    }
                    PuppetPose pose = PuppetPose.of(act, t, 0, stood, Load.NONE, 5.0F, right);
                    assertEquals(0.0D, pose.at().distanceTo(stood.at()), 0.12D, act + " at " + t);
                }
            }
        }
    }

    @Test
    void theTwoHandsAreMirrored() {
        for (PuppetAct act : PuppetAct.values()) {
            for (float t = 0.0F; t <= act.ticks(); t += 1.0F) {
                Vec3 left = PuppetPose.of(act, t, 2, stood(false), Load.NONE, 5.0F, false).at();
                Vec3 right = PuppetPose.of(act, t, 2, stood(true), Load.NONE, 5.0F, true).at();
                assertEquals(0.0D, left.add(right).x, 1.0E-9D, act + " at " + t);
                assertEquals(left.y, right.y, 1.0E-9D);
                assertEquals(left.z, right.z, 1.0E-9D);
            }
        }
    }

    @Test
    void nothingIsAtTheLens() {
        for (PuppetAct act : PuppetAct.values()) {
            for (float t = 0.0F; t <= act.ticks(); t += 0.5F) {
                for (int finger = 0; finger < Strand.FINGERS; finger++) {
                    PuppetPose pose = PuppetPose.of(act, t, finger, stood(true), new Load(new Vec3(0.0D, 0.0D, 1.0D), 1.0D), t, true);
                    assertTrue(pose.at().length() > 0.75D && pose.at().z > 0.4D, act + " at " + t + " is " + pose.at());
                }
            }
        }
    }

    @Test
    void theFingerThatThrowsGoesFromCurledToOut() {
        for (int finger = 0; finger < 4; finger++) {
            Fingers before = PuppetPose.of(PuppetAct.FLICK, PuppetPose.THROWN - 0.9F, finger, stood(true), Load.NONE, 0.0F, true).joints();
            Fingers after = PuppetPose.of(PuppetAct.FLICK, PuppetPose.THROWN + 0.5F, finger, stood(true), Load.NONE, 0.0F, true).joints();
            assertTrue(before.near(finger) > 0.7F && after.near(finger) < 0.2F, "finger " + finger);
        }
    }

    @Test
    void aFingerWithAStringOnItIsCurledRoundIt() {
        Fingers joints = PuppetPose.resting(0b00100, 0.0D, 0.0F);
        assertTrue(joints.ring() > joints.index() + 0.2F && joints.ring() > joints.little() + 0.2F);
    }

    @Test
    void aHandIsDrawnTheWayItsStringsPull() {
        Vec3 way = new Vec3(0.0D, 1.0D, 0.0D);
        double up = PuppetPose.of(PuppetAct.NONE, 0.0F, 0, stood(true), new Load(way, 1.0D), 0.0F, true).at().y;
        assertTrue(up > stood(true).at().y + 0.2D);
    }
}
