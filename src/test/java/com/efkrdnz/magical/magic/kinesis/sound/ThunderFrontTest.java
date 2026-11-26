package com.efkrdnz.magical.magic.kinesis.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class ThunderFrontTest {
    private static final Vec3 WAY = new Vec3(0.0D, 0.0D, 1.0D);

    private static ThunderFront front(double charge, Cup cup) {
        return ThunderFront.of(Vec3.ZERO, WAY, charge, cup, 1.0D, 1.0D);
    }

    @Test
    void aClapIsAWallAndThunderAHundredBlocks() {
        ThunderFront clap = front(0.0D, Cup.VOICE);
        assertEquals(16.0D, clap.length(), 1.0E-9D);
        assertEquals(0, clap.windup(), "a clap kept its wielder waiting");
        assertEquals(0, clap.rays());
        ThunderFront thunder = front(1.0D, Cup.VOICE);
        assertEquals(100.0D, thunder.length(), 1.0E-9D);
        assertEquals(26.0D, thunder.radius(100.0D), 1.0E-9D);
        assertEquals(ThunderFront.WINDUP, thunder.windup());
        assertTrue(front(1.0D, Cup.NEEDLE).length() <= ThunderFront.LONGEST);
        assertTrue(front(1.0D, Cup.NEEDLE).far() < front(1.0D, Cup.ROAR).far());
        assertEquals(16.0F, ThunderFront.damage(16.0F, 70.0F, 0.0D));
        assertEquals(70.0F, ThunderFront.damage(16.0F, 70.0F, 1.0D));
    }

    @Test
    void itMeetsABodyAsItPassesAndNotAgain() {
        ThunderFront thunder = front(1.0D, Cup.VOICE);
        AABB body = new AABB(9.7D, 0.0D, 59.7D, 10.3D, 1.8D, 60.3D);
        int met = 0;
        for (int age = 1; age <= thunder.runs(); age++) {
            double before = thunder.reached(age - 1);
            double now = thunder.reached(age);
            met += now > before && thunder.meets(body, before, now) ? 1 : 0;
        }
        assertTrue(met >= 1 && met <= 2, "met " + met);
        assertEquals(thunder.length(), thunder.reached(thunder.runs()), 1.0E-9D);
        assertFalse(thunder.meets(new AABB(29.0D, 0.0D, 59.0D, 30.0D, 2.0D, 60.0D), 55.0D, 65.0D));
    }

    @Test
    void itsLinesFillIt() {
        ThunderFront thunder = front(1.0D, Cup.VOICE);
        int dug = 0;
        for (int i = 0; i < thunder.rays(); i++) {
            assertTrue(thunder.holds(thunder.ray(i, 50.0D)), "line " + i + " left it");
            dug += thunder.digs(i) ? 1 : 0;
        }
        assertTrue(dug > thunder.rays() / 4 && dug < thunder.rays() * 0.6, "it dug along " + dug);
        ThunderFront half = front(0.5D, Cup.VOICE);
        for (int i = 0; i < half.rays(); i++) {
            assertFalse(half.digs(i));
        }
    }

    @Test
    void straightUpIsAWayToo() {
        ThunderFront up = ThunderFront.of(Vec3.ZERO, new Vec3(0.0D, 1.0D, 0.0D), 1.0D, Cup.VOICE, 1.0D, 1.0D);
        assertTrue(up.holds(up.ray(7, 40.0D)));
        assertEquals(1.0D, up.right().length(), 1.0E-9D);
    }
}
