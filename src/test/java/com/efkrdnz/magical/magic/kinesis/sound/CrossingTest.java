package com.efkrdnz.magical.magic.kinesis.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class CrossingTest {
    private static final Vec3 A = new Vec3(-3.0D, 0.0D, 0.0D);
    private static final Vec3 B = new Vec3(3.0D, 0.0D, 0.0D);

    private static AABB body(double x, double y, double z) {
        return new AABB(x - 0.3D, y - 0.9D, z - 0.3D, x + 0.3D, y + 0.9D, z + 0.3D);
    }

    @Test
    void theyCutOnlyWhereTheyMeet() {
        assertNull(Crossing.of(A, 2.9D, B, 2.9D));
        assertNull(Crossing.of(A, 1.0D, B, 8.0D), "one was inside the other");
        assertNull(Crossing.of(A, 2.0D, A, 2.0D), "a sound crossed itself");
        Crossing ring = Crossing.of(A, 5.0D, B, 5.0D);
        assertNotNull(ring);
        assertEquals(4.0D, ring.radius(), 1.0E-9D);
        assertEquals(0.0D, ring.centre().length(), 1.0E-9D);
        assertEquals(4.0D, ring.on(0.37D).length(), 1.0E-9D);
        assertEquals(0.0D, ring.on(0.37D).x, 1.0E-9D);
    }

    @Test
    void whatIsBetweenThemStandsOnIt() {
        Crossing ring = Crossing.of(A, 3.1D, B, 3.1D);
        assertNotNull(ring);
        assertTrue(ring.meets(body(0.0D, 0.0D, 0.0D), 0.0D), "what stood halfway was missed");
        assertFalse(ring.meets(body(-2.5D, 0.0D, 0.0D), 0.0D), "what stood by one of them was not");
        Crossing later = Crossing.of(A, 5.0D, B, 5.0D);
        assertNotNull(later);
        assertTrue(later.meets(body(0.0D, 0.0D, 4.0D), ring.radius()));
        assertTrue(later.meets(body(0.0D, 0.0D, 2.0D), ring.radius()), "what it ran over in one tick was missed");
        assertFalse(later.meets(body(0.0D, 0.0D, 8.0D), ring.radius()));
    }
}
