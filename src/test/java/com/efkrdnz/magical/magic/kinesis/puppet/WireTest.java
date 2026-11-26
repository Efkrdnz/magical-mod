package com.efkrdnz.magical.magic.kinesis.puppet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class WireTest {
    /** A man, at the origin. */
    private static final AABB BODY = new AABB(-0.3D, 0.0D, -0.3D, 0.3D, 1.8D, 0.3D);
    private static final Vec3 LEFT = new Vec3(-5.0D, 1.0D, 0.0D);
    private static final Vec3 RIGHT = new Vec3(5.0D, 1.0D, 0.0D);

    @Test
    void oneWhoRunsIntoItIsCutLevelWhereItIs() {
        Vec3 run = new Vec3(0.0D, 0.0D, 0.5D);
        Wire.Crossing met = Wire.cross(LEFT, RIGHT, LEFT, RIGHT, BODY, run);
        assertNotNull(met);
        assertEquals(0.5D, met.speed(), 1.0E-9D);
        assertEquals(1.0D, met.point().y, 1.0E-9D);
        assertEquals(1.0D, Math.abs(met.normal().y), 1.0E-9D, "it is cut along a level plane");
        assertEquals(-1.0D, met.way().z, 1.0E-9D, "and the wire goes the other way through them");
    }

    @Test
    void oneThatIsPulledThroughABodyCutsItTheSame() {
        Vec3 back = new Vec3(0.0D, 0.0D, -2.0D);
        Wire.Crossing met = Wire.cross(LEFT.add(back), RIGHT.add(back), LEFT.subtract(back), RIGHT.subtract(back), BODY, Vec3.ZERO);
        assertNotNull(met, "it went clean through in a tick");
        assertEquals(4.0D, met.speed(), 1.0E-9D);
    }

    @Test
    void aSlantedOneCutsOnASlant() {
        Vec3 run = new Vec3(0.0D, 0.0D, 0.6D);
        Wire.Crossing met = Wire.cross(new Vec3(-1.0D, 0.0D, 0.0D), new Vec3(1.0D, 2.0D, 0.0D), new Vec3(-1.0D, 0.0D, 0.0D), new Vec3(1.0D, 2.0D, 0.0D), BODY, run);
        assertNotNull(met);
        assertEquals(Math.sqrt(0.5D), Math.abs(met.normal().y), 1.0E-9D);
        assertEquals(0.0D, met.normal().z, 1.0E-9D, "the plane has the way they ran in it");
        assertEquals(1.0D, met.normal().length(), 1.0E-9D);
    }

    @Test
    void leaningOnItOrRunningAlongItOrPastItIsNothing() {
        assertNull(Wire.cross(LEFT, RIGHT, LEFT, RIGHT, BODY, new Vec3(0.0D, 0.0D, 0.15D)), "walking");
        assertNull(Wire.cross(LEFT, RIGHT, LEFT, RIGHT, BODY, new Vec3(0.6D, 0.0D, 0.0D)), "along it");
        Vec3 over = new Vec3(0.0D, 2.0D, 0.0D);
        assertNull(Wire.cross(LEFT.add(over), RIGHT.add(over), LEFT.add(over), RIGHT.add(over), BODY, new Vec3(0.0D, 0.0D, 0.6D)), "under it");
        assertNull(Wire.cross(LEFT, RIGHT, LEFT, RIGHT, BODY, new Vec3(0.0D, 0.0D, 40.0D)), "set down somewhere else");
    }

    @Test
    void theFasterTheHarderAndNotWithoutEnd() {
        assertEquals(12.0D, Wire.damage(0.2D), 1.0E-9D);
        assertEquals(24.0D, Wire.damage(3.0D), 1.0E-9D);
        assertTrue(Wire.damage(0.3D) > Wire.damage(0.25D));
    }

    @Test
    void howNearTwoLinesComeToOneAnother() {
        assertEquals(1.0D, Wire.between(LEFT, RIGHT, new Vec3(0.0D, 2.0D, -3.0D), new Vec3(0.0D, 2.0D, 3.0D)), 1.0E-9D);
        assertEquals(0.0D, Wire.between(LEFT, RIGHT, new Vec3(2.0D, 0.0D, 0.0D), new Vec3(2.0D, 3.0D, 0.0D)), 1.0E-9D);
        assertEquals(2.0D, Wire.between(LEFT, RIGHT, new Vec3(7.0D, 1.0D, 0.0D), new Vec3(9.0D, 1.0D, 0.0D)), 1.0E-9D, "past its end");
        assertEquals(1.0D, Wire.between(LEFT, RIGHT, new Vec3(-5.0D, 0.0D, 0.0D), new Vec3(5.0D, 0.0D, 0.0D)), 1.0E-9D, "side by side");
        assertEquals(3.0D, Wire.off(LEFT, RIGHT, new Vec3(1.0D, 4.0D, 0.0D)), 1.0E-9D);
    }
}
