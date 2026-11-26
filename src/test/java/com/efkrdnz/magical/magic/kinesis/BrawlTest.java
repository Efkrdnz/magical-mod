package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The blows of the Brawl stance: what a run of presses is, and what it hits. */
class BrawlTest {
    private static final int L = HandPair.LEFT;
    private static final int R = HandPair.RIGHT;
    private static final Vec3 EYE = new Vec3(0.0D, 1.6D, 0.0D);
    private static final Vec3 AHEAD = new Vec3(0.0D, 0.0D, 1.0D);

    private static Strike last(int gap, int... sides) {
        HandCombo combo = HandCombo.NOTHING;
        Strike strike = Strike.NONE;
        long now = 1000L;
        for (int side : sides) {
            HandCombo.Read read = combo.press(side, now, false);
            strike = read.strike();
            combo = read.next();
            now += gap;
        }
        return strike;
    }

    @Test
    void oneAndTwoPressesArePunches() {
        assertEquals(Strike.PUNCH, last(4, L));
        assertEquals(Strike.PUNCH, last(4, L, R));
        assertEquals(Strike.PUNCH, last(4, R, R));
        assertEquals(Strike.PUNCH, last(10, R, R, R));
    }

    @Test
    void alternatingThreeIsAnUppercutAndTwoThenTheOtherASweep() {
        assertEquals(Strike.UPPERCUT, last(4, L, R, L));
        assertEquals(Strike.UPPERCUT, last(4, R, L, R));
        assertEquals(Strike.SWEEP, last(10, R, R, L));
        assertEquals(Strike.SWEEP, last(10, L, L, R));
        assertEquals(Strike.SWEEP, last(10, L, R, R, L));
    }

    @Test
    void aFinisherAndALatePressBeginAgain() {
        assertEquals(Strike.PUNCH, last(4, L, R, L, R));
        assertEquals(Strike.PUNCH, last(4, L, R, L, R, L));
        assertEquals(Strike.UPPERCUT, last(4, L, R, L, R, L, R));
        assertEquals(Strike.UPPERCUT, last(HandCombo.WINDOW, L, R, L));
        assertEquals(Strike.PUNCH, last(HandCombo.WINDOW + 1, L, R, L));
    }

    @Test
    void aLungeOpensACombo() {
        HandCombo.Read lunge = HandCombo.NOTHING.press(L, 5L, true);
        assertEquals(Strike.LUNGE, lunge.strike());
        HandCombo.Read second = lunge.next().press(R, 10L, false);
        assertEquals(Strike.UPPERCUT, second.next().press(L, 15L, false).strike());
    }

    @Test
    void everyBlowIsOverAfterItHasLanded() {
        for (Strike strike : Strike.values()) {
            assertEquals(strike, Strike.byOrdinal(strike.ordinal()));
            assertTrue(strike.total() >= strike.lands());
            assertTrue(strike.total(0.01D) > strike.lands());
        }
        assertEquals(Strike.NONE, Strike.byOrdinal(99));
        assertEquals(Strike.PUNCH.total(), Strike.PUNCH.total(1.0D));
    }

    @Test
    void theHandsGrowWithTheRung() {
        for (int rung = 1; rung < KinesisLadder.RUNGS; rung++) {
            assertTrue(Brawl.hand(rung, 1.0D) > Brawl.hand(rung - 1, 1.0D));
            assertTrue(Brawl.reach(rung, 1.0D) > Brawl.reach(rung - 1, 1.0D));
            assertTrue(Brawl.shock(rung, 1.0D, Strike.SLAM) > Brawl.shock(rung - 1, 1.0D, Strike.SLAM));
            assertTrue(Brawl.damage(3.0F, rung, Strike.PUNCH) > Brawl.damage(3.0F, rung - 1, Strike.PUNCH));
        }
        assertEquals(Brawl.hand(0, 1.0D) * 2.0D, Brawl.hand(0, 4.0D), 1.0E-9D);
        assertEquals(Brawl.hand(4, 1.0D), Brawl.hand(40, 1.0D));
    }

    @Test
    void aCrashIsWorthTheFallUpToTwelveBlocks() {
        assertEquals(1.0D, Brawl.crash(-3.0D), 1.0E-9D);
        assertEquals(2.0D, Brawl.crash(6.0D), 1.0E-9D);
        assertEquals(3.0D, Brawl.crash(12.0D), 1.0E-9D);
        assertEquals(3.0D, Brawl.crash(90.0D), 1.0E-9D);
        assertEquals(1.0D, Brawl.falloff(0.0D, 4.0D), 1.0E-9D);
        assertEquals(0.5D, Brawl.falloff(9.0D, 4.0D), 1.0E-9D);
    }

    @Test
    void aStraightBlowHitsWhatIsAheadAndNothingElse() {
        double reach = Brawl.reach(0, 1.0D);
        double width = Brawl.width(0, 1.0D);
        assertTrue(Brawl.straight(body(0.0D, 2.5D), EYE, AHEAD, reach, width));
        assertTrue(Brawl.straight(body(0.0D, 0.0D), EYE, AHEAD, reach, width), "a body on top of the wielder");
        assertFalse(Brawl.straight(body(0.0D, reach + 1.0D), EYE, AHEAD, reach, width));
        assertFalse(Brawl.straight(body(2.5D, 2.0D), EYE, AHEAD, reach, width));
        assertFalse(Brawl.straight(body(0.0D, -2.5D), EYE, AHEAD, reach, width));
    }

    @Test
    void aSweepHitsToTheSidesAndNotBehind() {
        double reach = Brawl.reach(0, 1.0D);
        double width = Brawl.width(0, 1.0D);
        assertTrue(Brawl.swept(body(0.0D, 2.5D), EYE, AHEAD, reach, width));
        assertTrue(Brawl.swept(body(2.2D, 1.2D), EYE, AHEAD, reach, width));
        assertTrue(Brawl.swept(body(-2.2D, 1.2D), EYE, AHEAD, reach, width));
        assertFalse(Brawl.swept(body(0.0D, -2.0D), EYE, AHEAD, reach, width));
        assertFalse(Brawl.swept(body(0.0D, reach + 1.0D), EYE, AHEAD, reach, width));
        assertFalse(Brawl.swept(body(0.0D, 2.0D).move(0.0D, 8.0D, 0.0D), EYE, AHEAD, reach, width));
    }

    private static AABB body(double x, double z) {
        return new AABB(x - 0.3D, 0.0D, z - 0.3D, x + 0.3D, 1.8D, z + 0.3D);
    }
}
