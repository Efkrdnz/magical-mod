package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SwordhandTest {
    private static final Vec3 EYE = new Vec3(0.0D, 1.6D, 0.0D);
    private static final Vec3 LOOK = new Vec3(0.0D, 0.0D, 1.0D);
    private static final Vec3 SIDE = new Vec3(-1.0D, 0.0D, 0.0D);
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static boolean meets(double x, double z, Cut cut, WeaponKind kind) {
        AABB body = new AABB(x - 0.3D, 0.0D, z - 0.3D, x + 0.3D, 1.9D, z + 0.3D);
        return Swordhand.meets(body, EYE, SIDE, UP, LOOK, cut, kind, Swordhand.reach(4.0D, cut, kind));
    }

    @Test
    void theNumbersAreTheSpecs() {
        assertEquals(4.0D, Swordhand.blade(0, 1.0D), 1.0E-9D);
        assertEquals(7.0D, Swordhand.blade(4, 1.0D), 1.0E-9D);
        assertEquals(1.0D, Swordhand.worth(0, Cut.SLASH, WeaponKind.SWORD), 1.0E-9D);
        assertEquals(2.6D, Swordhand.worth(4, Cut.SLASH, WeaponKind.SWORD), 1.0E-9D);
        assertEquals(1.5D, Swordhand.worth(0, Cut.CHOP, WeaponKind.AXE), 1.0E-9D);
        assertEquals(0.6D, Swordhand.worth(0, Cut.FLURRY, WeaponKind.TWIN), 1.0E-9D);
        assertEquals(Swordhand.reach(4.0D, Cut.SLASH, WeaponKind.SWORD) * 1.4D, Swordhand.reach(4.0D, Cut.THRUST, WeaponKind.POLE), 1.0E-9D);
        assertEquals(9.0D, Swordhand.arrow(0, 1.0D, 0), 1.0E-9D);
        assertTrue(Swordhand.arrow(0, 0.1D, 0) < 2.0D, "a short press is a weak shot");
        assertEquals(1.0D, Swordhand.drawn(WeaponKind.BOW, 20), 1.0E-9D);
        assertTrue(Swordhand.drawn(WeaponKind.CROSSBOW, 20) < 1.0D);
    }

    @Test
    void aCutMeetsWhatIsBeforeItAndNotWhatIsBehindOrTooFar() {
        assertTrue(meets(0.0D, 4.0D, Cut.SLASH, WeaponKind.SWORD));
        assertTrue(meets(3.0D, 3.5D, Cut.SLASH, WeaponKind.SWORD), "forty degrees aside");
        assertFalse(meets(0.0D, -2.0D, Cut.SLASH, WeaponKind.SWORD), "behind");
        assertFalse(meets(0.0D, 9.0D, Cut.SLASH, WeaponKind.SWORD), "too far");
        assertFalse(meets(4.0D, 0.0D, Cut.SLASH, WeaponKind.SWORD), "square to the side");
        assertTrue(meets(4.0D, 1.0D, Cut.SWEEP, WeaponKind.SWORD), "a sweep is all before the wielder");
        assertTrue(meets(4.0D, 1.6D, Cut.SLASH, WeaponKind.GREAT), "a greatsword goes farther round");
    }

    @Test
    void aChopIsNarrowAndAThrustAStraightLine() {
        assertTrue(meets(0.0D, 4.0D, Cut.CHOP, WeaponKind.AXE));
        assertFalse(meets(3.0D, 3.5D, Cut.CHOP, WeaponKind.AXE));
        assertTrue(meets(0.0D, 7.5D, Cut.THRUST, WeaponKind.POLE), "a pole is longer");
        assertFalse(meets(2.5D, 5.0D, Cut.THRUST, WeaponKind.POLE));
    }

    @Test
    void aBlowIsCaughtFromBeforeAndNotFromAsideOrBehind() {
        assertTrue(Swordhand.isBefore(EYE, LOOK, new Vec3(0.0D, 0.0D, 2.0D)));
        assertTrue(Swordhand.isBefore(EYE, LOOK, new Vec3(1.5D, 3.0D, 1.0D)), "fifty-six degrees, and over");
        assertFalse(Swordhand.isBefore(EYE, LOOK, new Vec3(2.0D, 0.0D, 1.0D)), "sixty-three degrees");
        assertFalse(Swordhand.isBefore(EYE, LOOK, new Vec3(0.0D, 0.0D, -2.0D)));
        assertTrue(Swordhand.isBefore(EYE, new Vec3(0.0D, -1.0D, 0.0D), new Vec3(0.0D, 0.0D, -2.0D)), "straight down is no way to face");
    }

    @Test
    void theClocksOfTheCatchAndTheHostAreTheSpecs() {
        assertEquals(60, Swordhand.catchEvery(1, 60));
        assertEquals(30, Swordhand.catchEvery(4, 60));
        assertEquals(3.5D, 10.0D * Swordhand.FOLLOWING, 1.0E-9D);
        assertTrue(Swordhand.hostBlade(4) < Swordhand.blade(0, 1.0D), "they are as long as the hands' own");
    }

    @Test
    void aBodyAtTheFeetIsMetWhateverTheAngle() {
        AABB on = new AABB(-0.3D, 1.0D, -0.3D, 0.3D, 1.8D, 0.3D);
        assertTrue(Swordhand.meets(on, EYE, SIDE, UP, LOOK, Cut.SLASH, WeaponKind.SWORD, 6.0D));
    }
}
