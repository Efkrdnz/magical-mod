package com.efkrdnz.magical.magic.kinesis.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class BurstTest {
    private static final Burst BURST = new Burst(Vec3.ZERO, 3.5D, Burst.SPEED);
    private static final AABB FAR = new AABB(2.0D, -1.0D, -0.3D, 2.6D, 0.8D, 0.3D);

    @Test
    void aShellIsWhereItIsAndNotBehind() {
        assertFalse(BURST.meets(FAR, 0.0D, 1.9D));
        assertTrue(BURST.meets(FAR, 1.9D, 2.1D));
        assertFalse(BURST.meets(FAR, 3.0D, 3.5D), "it met what it had passed");
        AABB round = new AABB(-0.3D, -0.9D, -0.3D, 0.3D, 0.9D, 0.3D);
        assertTrue(BURST.meets(round, 0.0D, 0.9D), "it missed what it began in");
    }

    @Test
    void itEndsWhereItEnds() {
        assertEquals(3.5D, BURST.radius(100.0D));
        assertEquals(4, BURST.ticks());
        assertEquals(1.0F, BURST.share(new AABB(-1.0D, -1.0D, -1.0D, 1.0D, 1.0D, 1.0D)));
        assertTrue(BURST.share(FAR) < 1.0F && BURST.share(FAR) > 0.55F);
    }
}
