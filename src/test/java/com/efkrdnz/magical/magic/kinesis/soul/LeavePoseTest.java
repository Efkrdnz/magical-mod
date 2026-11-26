package com.efkrdnz.magical.magic.kinesis.soul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class LeavePoseTest {
    private static final Vec3 POST = new Vec3(1.0D, -0.6D, 1.3D);

    @Test
    void itLeavesItsPostSmoothlyAndGoesIn() {
        assertEquals(0.0D, LeavePose.of(0.0F, POST, true, 0.5D).at().distanceTo(POST), 1.0E-6D);
        for (float t = 0.0F; t < LeavePose.TICKS; t += 0.05F) {
            double step = LeavePose.of(t, POST, true, 0.5D).at().distanceTo(LeavePose.of(t + 0.05F, POST, true, 0.5D).at());
            assertTrue(step < 0.12D, "a jump of " + step + " at " + t);
        }
        assertTrue(LeavePose.of(9.0F, POST, true, 0.5D).at().length() < 0.6D, "the hand is not at the chest");
    }

    @Test
    void oneIsTheMirrorOfTheOther() {
        Vec3 mirrored = new Vec3(-POST.x, POST.y, POST.z);
        for (float t = 0.0F; t <= LeavePose.TICKS; t += 1.0F) {
            Vec3 right = LeavePose.of(t, POST, true, 0.5D).palm();
            Vec3 left = LeavePose.of(t, mirrored, false, 0.5D).palm();
            assertEquals(right.x, -left.x, 1.0E-9D);
            assertEquals(right.z, left.z, 1.0E-9D);
        }
    }
}
