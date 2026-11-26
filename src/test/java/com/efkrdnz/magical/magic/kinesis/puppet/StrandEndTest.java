package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A string is in one place of a body, whichever way it turns. */
class StrandEndTest {
    private static final double WIDTH = 0.6D;
    private static final double HEIGHT = 1.8D;

    private static Vec3 again(Vec3 off, float from, float to) {
        return StrandEnd.off(StrandEnd.part(off, from, WIDTH, HEIGHT), to, WIDTH, HEIGHT);
    }

    @Test
    void itIsWhereItWentIn() {
        for (float yaw = -180.0F; yaw < 180.0F; yaw += 35.0F) {
            Vec3 off = new Vec3(0.2D, 1.1D, -0.15D);
            assertEquals(0.0D, again(off, yaw, yaw).distanceTo(off), 1.0E-9D);
        }
    }

    @Test
    void itTurnsWithTheBody() {
        // In the chest of something that looks along z, and then along -x.
        Vec3 turned = again(new Vec3(0.0D, 1.2D, 0.3D), 0.0F, 90.0F);
        assertEquals(0.0D, turned.distanceTo(new Vec3(-0.3D, 1.2D, 0.0D)), 1.0E-9D);
    }

    @Test
    void itIsNeverOutsideOfTheBody() {
        Vec3 off = again(new Vec3(3.0D, 4.0D, 0.0D), 0.0F, 0.0F);
        assertTrue(off.y <= HEIGHT && off.horizontalDistance() <= WIDTH * 0.5D + 1.0E-9D, off.toString());
        assertTrue(again(new Vec3(0.0D, -1.0D, 0.0D), 0.0F, 0.0F).y > 0.0D);
    }
}
