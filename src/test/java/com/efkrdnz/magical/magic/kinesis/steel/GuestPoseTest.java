package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class GuestPoseTest {
    @Test
    void theBladeIsBetweenThePalmsWhileTheyHoldIt() {
        for (double t = 3.0D; t < GuestPose.HELD; t += 0.25D) {
            GuestPose pose = GuestPose.caught(t);
            Vec3 to = GuestPose.PALMS.subtract(pose.at());
            double along = to.dot(pose.blade());
            assertTrue(along > 0.0D && along < pose.length(), "the palms are off the end of it");
            assertTrue(to.subtract(pose.blade().scale(along)).length() < 0.12D, "the palms are beside it");
            Vec3 tip = pose.at().add(pose.blade().scale(pose.length()));
            assertTrue(tip.z > 0.75D, "the point is at the lens: " + tip);
        }
    }

    @Test
    void itGoesBehindTheBack() {
        GuestPose pose = GuestPose.caught(GuestPose.TAKEN);
        assertTrue(pose.at().z < -0.5D);
        Vec3 last = null;
        for (double t = 0.0D; t <= GuestPose.TAKEN; t += 0.1D) {
            Vec3 at = GuestPose.caught(t).at();
            assertTrue(last == null || at.distanceTo(last) < 0.12D, "it jumps at " + t);
            last = at;
        }
    }

    @Test
    void theFanIsBehindAndSpreadEvenly() {
        for (int count = 1; count <= 4; count++) {
            for (int i = 0; i < count; i++) {
                GuestPose pose = GuestPose.fan(i, count, 1.8D, 40.0D);
                assertTrue(pose.at().z < -0.3D && pose.blade().y > 0.5D);
                assertEquals(1.0D, pose.blade().length(), 1.0E-6D);
                if (i > 0) {
                    assertTrue(pose.blade().x > GuestPose.fan(i - 1, count, 1.8D, 40.0D).blade().x + 0.2D);
                }
            }
        }
    }
}
