package com.efkrdnz.magical.magic.kinesis.sound;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class ArrivalTest {
    private static final AABB BODY = new AABB(-0.3D, 0.0D, -0.3D, 0.3D, 1.8D, 0.3D);

    @Test
    void itIsInTimeOnlyWhenItIsNearlyThere() {
        Vec3 step = new Vec3(0.0D, 0.0D, -1.0D);
        assertTrue(Arrival.isDue(new Vec3(0.0D, 1.0D, 8.0D), step, BODY, 0.0D));
        assertFalse(Arrival.isDue(new Vec3(0.0D, 1.0D, 14.0D), step, BODY, 0.0D), "it was stopped long before it came");
        assertFalse(Arrival.isDue(new Vec3(0.0D, 1.0D, 4.0D), step.scale(-1.0D), BODY, 0.0D), "what was leaving was stopped");
        assertFalse(Arrival.isDue(new Vec3(5.0D, 1.0D, 5.0D), step, BODY, 0.0D), "what would miss was stopped");
        assertFalse(Arrival.isDue(new Vec3(0.0D, 1.0D, 1.0D), Vec3.ZERO, BODY, 0.0D));
    }
}
