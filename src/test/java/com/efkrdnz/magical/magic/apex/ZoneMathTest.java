package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class ZoneMathTest {
    @Test
    void zonesIncludeTheirDrawnBoundaries() {
        Vec3 centre = Vec3.ZERO;
        assertTrue(ZoneMath.ringWall(new Vec3(16, 12, 0), centre, 16, 4, 12));
        assertFalse(ZoneMath.ringWall(new Vec3(19, 4, 0), centre, 16, 4, 12));
        assertTrue(ZoneMath.sphere(new Vec3(0, 0, 14), centre, 14));
        assertTrue(ZoneMath.shell(new Vec3(0, 0, 16), centre, 16, 5));
        assertTrue(ZoneMath.capsule(new Vec3(2, 5, 0), Vec3.ZERO, new Vec3(0, 10, 0), 2));
        assertFalse(ZoneMath.capsule(new Vec3(2.01, 5, 0), Vec3.ZERO, new Vec3(0, 10, 0), 2));
    }
}
