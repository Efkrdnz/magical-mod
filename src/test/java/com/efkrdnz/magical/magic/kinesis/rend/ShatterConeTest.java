package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

final class ShatterConeTest {
    private static final ShatterCone CONE = ShatterCone.of(new Vec3(0.0D, 64.0D, 0.0D), new Vec3(0.0D, 0.0D, 2.0D), 1.0D, 1.0D);

    private static AABB body(double x, double z) {
        return new AABB(x - 0.3D, 63.0D, z - 0.3D, x + 0.3D, 64.8D, z + 0.3D);
    }

    @Test
    void itWaitsThenRunsThirtyTwoBlocksAtTwoATick() {
        assertEquals(0.0D, CONE.reached(ShatterCone.WINDUP));
        assertEquals(2.0D, CONE.reached(ShatterCone.WINDUP + 1));
        assertEquals(32.0D, CONE.reached(400));
        assertEquals(ShatterCone.WINDUP + 16, CONE.runs());
        assertEquals(CONE.length(), CONE.reached(CONE.runs()));
    }

    @Test
    void itIsTwoWideAtTheCrackAndTwelveAtTheEnd() {
        assertEquals(2.0D, CONE.radius(0.0D));
        assertEquals(12.0D, CONE.radius(32.0D));
        assertTrue(CONE.holds(new Vec3(11.0D, 64.0D, 31.0D)));
        assertFalse(CONE.holds(new Vec3(11.0D, 64.0D, 10.0D)));
        assertFalse(CONE.holds(new Vec3(0.0D, 64.0D, -1.0D)));
        assertFalse(CONE.holds(new Vec3(0.0D, 64.0D, 33.0D)));
    }

    @Test
    void theFrontMeetsABodyOverItsRunAndNoneBehindOrBeside() {
        int met = 0;
        for (int age = ShatterCone.WINDUP; age < CONE.runs(); age++) {
            met += CONE.meets(body(0.0D, 15.0D), CONE.reached(age), CONE.reached(age + 1)) ? 1 : 0;
        }
        assertTrue(met >= 1, "the front ran past it");
        assertFalse(CONE.meets(body(0.0D, -4.0D), 0.0D, 32.0D), "behind the crack");
        assertFalse(CONE.meets(body(9.0D, 4.0D), 0.0D, 32.0D), "beside it");
        assertTrue(CONE.meets(body(1.5D, 0.2D), 0.0D, 2.0D), "right in the crack");
    }

    @Test
    void itWearsOutOnTheWay() {
        assertEquals(1.0F, CONE.share(0.0D));
        assertEquals(0.4F, CONE.share(32.0D), 1.0E-6F);
        assertEquals(2.4D, CONE.thrown(0.0D));
        assertTrue(CONE.thrown(32.0D) < CONE.thrown(16.0D));
    }

    @Test
    void tuningMovesTheReachByItsRootAndTheSpeedAsItIs() {
        ShatterCone tuned = ShatterCone.of(Vec3.ZERO, new Vec3(0.0D, 0.0D, 1.0D), 4.0D, 2.0D);
        assertEquals(64.0D, tuned.length());
        assertEquals(24.0D, tuned.radius(tuned.length()));
        assertEquals(CONE.runs(), tuned.runs());
    }

    @Test
    void everythingInItIsInsideItsBoundsAndTheSecondLayerIsRaggedAndSteady() {
        for (double along = 0.0D; along < 32.0D; along += 0.5D) {
            assertTrue(CONE.bounds(0.0D, 32.0D).contains(0.0D, 64.0D + CONE.radius(along) - 0.01D, along));
        }
        int deeper = 0;
        for (int x = 0; x < 100; x++) {
            BlockPos pos = new BlockPos(x, 60, x * 7);
            deeper += ShatterCone.goesDeeper(pos) ? 1 : 0;
            assertEquals(ShatterCone.goesDeeper(pos), ShatterCone.goesDeeper(pos));
        }
        assertTrue(deeper > 35 && deeper < 85, deeper + " of a hundred");
        assertTrue(ShatterCone.face(BlockPos.ZERO, Direction.UP).y > 1.0D);
    }
}
