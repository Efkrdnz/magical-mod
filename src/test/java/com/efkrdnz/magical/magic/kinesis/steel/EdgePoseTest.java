package com.efkrdnz.magical.magic.kinesis.steel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Home, slowly; and two that cross. */
class EdgePoseTest {
    private static BladePose.Frame frame(boolean right) {
        return new BladePose.Frame(new Vec3(right ? 0.9D : -0.9D, -0.5D, 1.2D), 0.6D, 5.0D, 6.0D, 1200.0D, null, 0.0D);
    }

    private static EdgePose sheathe(double t, boolean right) {
        return EdgePose.sheathe(t, Cut.SLASH, WeaponKind.SWORD, frame(right), right);
    }

    @Test
    void itNeverJumps() {
        for (boolean right : new boolean[] {true, false}) {
            for (Cut before : new Cut[] {Cut.SLASH, Cut.RISING, Cut.SWEEP, Cut.LUNGE, Cut.CHOP, Cut.FLURRY, Cut.NONE}) {
                Vec3 last = EdgePose.sheathe(0.0D, before, WeaponKind.SWORD, frame(right), right).pose().at();
                Vec3 lastQuarter = EdgePose.quarter(0.0D, 19.5D, before, WeaponKind.SWORD, frame(right), right).at();
                Vec3 lastFist = EdgePose.fist(0.0D, frame(!right), !right).at();
                for (double t = 0.1D; t <= 44.0D; t += 0.1D) {
                    Vec3 now = EdgePose.sheathe(t, before, WeaponKind.SWORD, frame(right), right).pose().at();
                    assertTrue(now.distanceTo(last) < 0.6D, before + " jumps at " + t + ": " + last + " to " + now);
                    last = now;
                    Vec3 quarter = EdgePose.quarter(t, 19.5D, before, WeaponKind.SWORD, frame(right), right).at();
                    assertTrue(quarter.distanceTo(lastQuarter) < 0.8D, "a quarter jumps at " + t + " after " + before);
                    lastQuarter = quarter;
                    Vec3 fist = EdgePose.fist(t, frame(!right), !right).at();
                    assertTrue(fist.distanceTo(lastFist) < 0.3D, "a fist jumps at " + t);
                    lastFist = fist;
                }
            }
        }
    }

    @Test
    void theBladeGoesInAtTheOtherFistAndIsWhollyInAtTheClick() {
        EdgePose out = sheathe(EdgePose.SLIDES, true);
        Vec3 point = out.pose().at().add(out.pose().blade().scale(out.pose().length()));
        assertEquals(0.0D, point.distanceTo(EdgePose.mouth(true)), 0.15D, "its point is not at the mouth");
        assertTrue(EdgePose.fist(20.0D, frame(false), false).at().distanceTo(EdgePose.mouth(true)) < 0.2D, "there is nothing for it to go into");
        EdgePose home = sheathe(EdgePose.HOME, true);
        assertNotNull(home.mouth());
        assertTrue(home.pose().at().distanceTo(home.mouth()) < 0.41D * home.pose().length(), "it is not home");
        assertTrue(sheathe(28.0D, true).pose().at().distanceTo(home.mouth()) > 0.45D * home.pose().length(), "it is home too soon");
        assertNull(sheathe(10.0D, true).mouth());
        assertNull(sheathe(43.0D, true).mouth());
    }

    @Test
    void twoComeDownEachAtItsTime() {
        BladePose left = EdgePose.quarter(19.5D, 19.5D, Cut.NONE, WeaponKind.SWORD, frame(false), false);
        BladePose right = EdgePose.quarter(19.5D, 23.75D, Cut.SLASH, WeaponKind.SWORD, frame(true), true);
        assertTrue(left.blade().z > 0.99D, "the left has not landed: " + left.blade());
        assertTrue(right.blade().z < 0.2D, "the right has not waited: " + right.blade());
        assertTrue(left.at().add(left.blade().scale(left.length())).z > 5.0D, "it is short of what it cuts");
    }
}
