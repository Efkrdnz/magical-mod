package com.efkrdnz.magical.magic.kinesis.soul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SoulMathTest {
    private static final Vec3 LOOK = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Vec3 RIGHT = new Vec3(-1.0D, 0.0D, 0.0D);

    @Test
    void aSoulHangsOnTheSideOfItsHandAndAhead() {
        Vec3 right = SoulMath.held(Vec3.ZERO, LOOK, RIGHT, true, SoulMath.HELD);
        Vec3 left = SoulMath.held(Vec3.ZERO, LOOK, RIGHT, false, SoulMath.HELD);
        assertTrue(right.dot(RIGHT) > 0.4D && left.dot(RIGHT) < -0.4D);
        assertEquals(SoulMath.HELD, right.z, 1.0E-9D);
        assertTrue(right.y < 0.0D, "it hangs under the crosshair");
    }

    @Test
    void theScrollStaysInReach() {
        assertEquals(SoulMath.NEAREST, SoulMath.reach(SoulMath.NEAREST, -5));
        assertEquals(SoulMath.FARTHEST, SoulMath.reach(SoulMath.FARTHEST, 5));
    }

    @Test
    void aSpiritIsOnlyPulledPastItsTether() {
        assertEquals(Vec3.ZERO, SoulMath.tether(new Vec3(SoulMath.TETHER - 1.0D, 0.0D, 0.0D), Vec3.ZERO));
        Vec3 pull = SoulMath.tether(new Vec3(SoulMath.TETHER + 4.0D, 0.0D, 0.0D), Vec3.ZERO);
        assertTrue(pull.x < 0.0D && pull.length() <= 1.5D);
    }

    @Test
    void aShareOfHealthIsCarriedAndNeverKills() {
        assertEquals(5.0F, SoulMath.share(10.0F, 20.0F, 10.0F));
        assertEquals(1.0F, SoulMath.share(0.1F, 100.0F, 20.0F));
        assertEquals(20.0F, SoulMath.share(30.0F, 20.0F, 20.0F));
    }

    @Test
    void aCordLeavesOneWhoIsNotToBeKilledALittle() {
        assertEquals(6.0F, SoulMath.sparing(6.0F, 20.0F));
        assertEquals(19.0F, SoulMath.sparing(24.0F, 20.0F));
        assertEquals(0.0F, SoulMath.sparing(24.0F, 0.5F));
    }
}
