package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.rend.GateMath.Face;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class GateMathTest {
    private static final Vec3 SOUTH = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Vec3 EAST = new Vec3(1.0D, 0.0D, 0.0D);
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static void same(Vec3 wanted, Vec3 got) {
        assertTrue(wanted.distanceTo(got) < 1.0E-6D, wanted + " is not " + got);
    }

    @Test
    void aFaceIsARightHandedFrameWhateverWayItLooks() {
        for (Vec3 way : new Vec3[] {SOUTH, EAST, UP, UP.scale(-1.0D), new Vec3(1.0D, 2.0D, -3.0D), Vec3.ZERO}) {
            Face face = Face.of(Vec3.ZERO, way);
            assertEquals(1.0D, face.normal().length(), 1.0E-9D);
            assertEquals(1.0D, face.right().length(), 1.0E-9D);
            assertEquals(1.0D, face.up().length(), 1.0E-9D);
            assertEquals(0.0D, face.right().dot(face.normal()), 1.0E-9D);
            assertEquals(0.0D, face.up().dot(face.normal()), 1.0E-9D);
            same(face.up(), face.right().cross(face.normal()));
        }
        assertTrue(Face.of(Vec3.ZERO, SOUTH).up().y > 0.99D, "an upright face stands on its head");
    }

    @Test
    void acrossIsFromOneSideToTheOtherInsideTheRadius() {
        Face face = Face.of(new Vec3(0.0D, 64.0D, 5.0D), SOUTH);
        Vec3 at = GateMath.crossing(face, 2.0D, new Vec3(1.0D, 64.0D, 4.0D), new Vec3(1.0D, 64.0D, 6.0D));
        same(new Vec3(1.0D, 64.0D, 5.0D), at);
        assertNotNull(GateMath.crossing(face, 2.0D, new Vec3(0.0D, 64.0D, 6.0D), new Vec3(0.0D, 64.0D, 4.0D)), "from behind");
        assertNull(GateMath.crossing(face, 2.0D, new Vec3(3.0D, 64.0D, 4.0D), new Vec3(3.0D, 64.0D, 6.0D)), "past its rim");
        assertNull(GateMath.crossing(face, 2.0D, new Vec3(0.0D, 64.0D, 3.0D), new Vec3(0.0D, 64.0D, 4.0D)), "not there yet");
        assertNull(GateMath.crossing(face, 2.0D, new Vec3(0.0D, 64.0D, 4.0D), new Vec3(0.0D, 64.0D, 4.0D)), "standing still");
    }

    @Test
    void speedAndPlaceAreTurnedFromTheOneFaceToTheOther() {
        Face south = Face.of(new Vec3(0.0D, 64.0D, 0.0D), SOUTH);
        Face east = Face.of(new Vec3(20.0D, 70.0D, 0.0D), EAST);
        same(EAST.scale(1.5D), GateMath.turn(south, east, SOUTH.scale(1.5D)));
        same(UP, GateMath.turn(south, east, UP));
        Vec3 velocity = new Vec3(0.3D, -0.4D, 1.1D);
        assertEquals(velocity.length(), GateMath.turn(south, east, velocity).length(), 1.0E-9D);
        same(velocity, GateMath.turn(east, south, GateMath.turn(south, east, velocity)));
        Vec3 out = GateMath.out(south, east, new Vec3(0.0D, 64.5D, 0.0D), SOUTH);
        same(new Vec3(20.0D + GateMath.CLEAR, 70.5D, 0.0D), out);
        assertTrue(GateMath.out(south, east, new Vec3(0.0D, 64.5D, 0.0D), SOUTH.scale(-1.0D)).x < 20.0D, "came out on the side it went in on");
    }
}
