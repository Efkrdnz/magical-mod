package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class RipPoseTest {
    private static final double REST = 0.5D;
    private static final Vec3 POST = new Vec3(1.0D, -0.6D, -1.7D);

    private static RipPose rip(float t, double half) {
        return RipPose.rip(t, half, POST, true, REST);
    }

    @Test
    void theHandsDrawBackThenDiveAndAreInTheAirBeforeItGives() {
        assertEquals(POST, rip(0.0F, 0.0D).at());
        assertEquals(1.0D, rip(0.0F, 0.0D).home());
        assertTrue(rip(2.5F, 0.0D).at().z < -1.2D, "drawn back in front of it");
        Vec3 struck = rip(RipPose.STRUCK, 0.0D).at();
        assertTrue(struck.z > -0.1D && struck.x < 0.3D, "in, side by side: " + struck);
        assertTrue(RipPose.STRUCK < TearSize.BURIED, "in before it opens");
    }

    @Test
    void theHandsStayOnTheEdgesTheyPull() {
        for (double half : new double[] {0.3D, 1.0D, 2.0D, 4.0D, 6.0D}) {
            for (float t = 12.0F; t < 120.0F; t += 0.7F) {
                RipPose pose = rip(t, half);
                assertTrue(Math.abs(pose.at().x - half) < 0.25D + 0.03D * half, "at " + t + " the edge is " + half + ", the hand " + pose.at().x);
                assertTrue(pose.at().z < 0.0D && pose.at().z > -0.6D * pose.scale(), "the knuckles are out and the fingers in: " + pose.at().z);
                assertEquals(0.0D, pose.home());
            }
        }
    }

    @Test
    void theTwoAreMirrored() {
        Vec3 post = new Vec3(-POST.x, POST.y, POST.z);
        for (float t = 0.0F; t < 40.0F; t += 1.3F) {
            RipPose right = rip(t, 1.4D);
            RipPose left = RipPose.rip(t, 1.4D, post, false, REST);
            // The shaking of the two is not in step, which is all that is not the same.
            assertEquals(right.at().x, -left.at().x, 0.12D);
            assertEquals(right.palm().x, -left.palm().x, 1.0E-9D);
            assertEquals(right.scale(), left.scale(), 1.0E-9D);
        }
    }

    @Test
    void everyPoseIsHomeInTimeAndNeverJumps() {
        Vec3 release = null;
        Vec3 recoil = null;
        for (float t = 0.0F; t <= 12.0F; t += 0.25F) {
            Vec3 at = RipPose.release(t, 2.0D, POST, true, REST).at();
            Vec3 back = RipPose.recoil(t, 0.2D, POST, true, REST).at();
            if (release != null) {
                assertTrue(at.distanceTo(release) < 0.9D, "released, at " + t);
                assertTrue(back.distanceTo(recoil) < 0.6D, "recoiled, at " + t);
            }
            release = at;
            recoil = back;
        }
        assertEquals(0.0D, release.distanceTo(POST), 1.0E-6D);
        assertEquals(0.0D, recoil.distanceTo(POST), 1.0E-6D);
        RipPose home = RipPose.release(12.0F, 2.0D, POST, true, REST);
        assertEquals(1.0D, home.home(), 1.0E-9D);
        assertEquals(REST, home.scale(), 1.0E-9D);
        assertEquals(0.0D, home.reach(), 1.0E-9D);
    }

    @Test
    void aReleaseBeginsWhereThePullEnded() {
        for (double half : new double[] {0.4D, 2.0D, 5.0D}) {
            RipPose pulled = rip(60.0F, half);
            RipPose let = RipPose.release(0.0F, half, POST, true, REST);
            assertEquals(pulled.scale(), let.scale(), 1.0E-9D);
            assertTrue(pulled.at().distanceTo(let.at()) < 0.3D, "a jump of " + pulled.at().distanceTo(let.at()) + " at " + half);
        }
    }

    @Test
    void theClapMeetsInTheMiddleAsTheOpeningIsShut() {
        RipPose met = RipPose.shut(7.0F, 2.0D, POST, true, REST);
        assertTrue(met.at().x < 0.3D, "they are together when it shuts: " + met.at().x);
        assertTrue(RipPose.shut(4.0F, 2.0D, POST, true, REST).at().x > 2.0D, "from outside its edges");
        assertEquals(0.0D, RipPose.shut(14.0F, 2.0D, POST, true, REST).at().distanceTo(POST), 1.0E-6D);
    }
}
