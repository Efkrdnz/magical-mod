package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Where a striking hand goes: out from its post, on the mark as the blow lands, and home. */
class StrikePoseTest {
    private static final double REST = 0.62D;

    private static StrikePose.Frame frame(Strike strike, int rung, boolean right) {
        return new StrikePose.Frame(new Vec3(right ? 0.9D : -0.9D, -0.3D, 0.4D), new Vec3(0.0D, -1.6D, 2.5D),
                Brawl.hand(rung, 1.0D), Brawl.reach(rung, 1.0D), REST, strike.total());
    }

    private static StrikePose at(Strike strike, float t, int rung, boolean right) {
        return StrikePose.of(strike, t, frame(strike, rung, right), right);
    }

    @Test
    void aBlowBeginsAndEndsAtThePost() {
        for (Strike strike : Strike.values()) {
            if (strike == Strike.NONE || strike == Strike.PLUNGE || strike == Strike.CRASH) {
                continue;
            }
            for (boolean right : new boolean[] {true, false}) {
                Vec3 post = frame(strike, 2, right).post();
                assertEquals(0.0D, at(strike, 0.0F, 2, right).at().distanceTo(post), 1.0E-6D, strike + " begins elsewhere");
                assertEquals(0.0D, at(strike, strike.total(), 2, right).at().distanceTo(post), 1.0E-6D, strike + " ends elsewhere");
                assertEquals(REST, at(strike, 0.0F, 2, right).scale(), 1.0E-6D);
                assertEquals(REST, at(strike, strike.total(), 2, right).scale(), 1.0E-6D);
            }
        }
    }

    @Test
    void nothingJumps() {
        for (Strike strike : Strike.values()) {
            if (strike == Strike.NONE || strike == Strike.CRASH) {
                continue;
            }
            for (float t = 0.0F; t < strike.total(); t += 0.05F) {
                double step = at(strike, t, 1, true).at().distanceTo(at(strike, t + 0.05F, 1, true).at());
                assertTrue(step < 0.9D, strike + " jumps " + step + " at " + t);
            }
        }
    }

    @Test
    void aPunchLandsAtItsReachAndAtItsFullSize() {
        for (int rung = 0; rung < KinesisLadder.RUNGS; rung++) {
            StrikePose landed = at(Strike.PUNCH, Strike.PUNCH.lands(), rung, true);
            assertEquals(Brawl.hand(rung, 1.0D), landed.scale(), 1.0E-6D);
            assertTrue(landed.at().z > Brawl.reach(rung, 1.0D) * 0.6D && landed.at().z <= Brawl.reach(rung, 1.0D));
            assertTrue(Math.abs(landed.at().x) < Brawl.width(rung, 1.0D));
        }
    }

    @Test
    void aPunchIsNoBiggerThanItStoodUntilItHasLeftTheEyes() {
        for (int rung = 0; rung < KinesisLadder.RUNGS; rung++) {
            for (float t = 0.0F; t <= Strike.PUNCH.lands(); t += 0.1F) {
                StrikePose pose = at(Strike.PUNCH, t, rung, true);
                if (pose.at().z < 0.4D) {
                    assertTrue(pose.scale() < REST * 1.2D, "a fist of " + pose.scale() + " beside the eye at " + t);
                }
            }
        }
    }

    @Test
    void anUppercutRisesASweepCrossesAndASlamFallsOnItsMark() {
        assertTrue(at(Strike.UPPERCUT, 2.4F, 2, true).at().y < 0.0D);
        assertTrue(at(Strike.UPPERCUT, 4.0F, 2, true).at().y > 0.5D);
        assertTrue(at(Strike.SWEEP, 2.0F, 2, true).at().x > 1.0D);
        assertTrue(at(Strike.SWEEP, 5.0F, 2, true).at().x < -1.0D);
        assertTrue(at(Strike.SLAM, 5.5F, 2, true).at().y > 1.0D);
        Vec3 slam = at(Strike.SLAM, 9.0F, 2, true).at();
        assertEquals(-1.6D, slam.y, 1.0E-6D);
        assertEquals(2.5D, slam.z, 1.0E-6D);
    }

    @Test
    void theHandsMirror() {
        for (Strike strike : Strike.values()) {
            if (strike == Strike.NONE) {
                continue;
            }
            for (float t : new float[] {0.0F, 1.0F, 2.5F, 4.0F, 8.0F}) {
                StrikePose right = at(strike, t, 3, true);
                StrikePose left = at(strike, t, 3, false);
                assertEquals(right.at().x, -left.at().x, 1.0E-6D, strike + " at " + t);
                assertEquals(right.at().y, left.at().y, 1.0E-6D);
                assertEquals(right.palm().x, -left.palm().x, 1.0E-6D);
            }
        }
    }
}
