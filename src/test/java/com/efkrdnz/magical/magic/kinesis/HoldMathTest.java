package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class HoldMathTest {

    @Test
    void aWhirlGathersSpeedAndThenHoldsIt() {
        double last = 0.0D;
        for (int age = 0; age <= HoldMath.WHIRL_SPIN_UP; age += 5) {
            double speed = HoldMath.whirlSpeed(age, 0);
            assertTrue(speed > last, "slower at " + age);
            last = speed;
        }
        assertEquals(last, HoldMath.whirlSpeed(5000, 0), 1.0E-9D);
        assertEquals(HoldMath.whirlSpeed(0, 0), HoldMath.whirlSpeed(-4, 0), 1.0E-9D);
    }

    @Test
    void aFullWhirlIsWorthAboutAThrowOfItsRung() {
        for (int rung = 0; rung < KinesisLadder.RUNGS; rung++) {
            double blocks = HoldMath.whirlSpeed(HoldMath.WHIRL_SPIN_UP, rung) * HoldMath.whirlRadius(rung, 1.0D) * 20.0D;
            assertTrue(blocks > HandMath.SAFE_SPEED * 2.0D, "a whirl at rung " + rung + " hurts nobody");
            assertTrue(blocks < HandMath.throwCap(rung) * 1.35D, "rung " + rung + " whirls at " + blocks);
        }
    }

    @Test
    void aWhirlPointIsOnItsCircle() {
        Vec3 centre = new Vec3(3.0D, 70.0D, -2.0D);
        for (double angle = 0.0D; angle < 7.0D; angle += 0.5D) {
            Vec3 at = HoldMath.whirlPoint(centre, angle, 3.5D);
            assertEquals(3.5D, at.distanceTo(centre), 1.0E-9D);
            assertEquals(centre.y, at.y, 1.0E-9D);
        }
    }

    @Test
    void drinkingFromManyPaysMoreInAllAndLessFromEach() {
        for (int rung = 1; rung < KinesisLadder.RUNGS; rung++) {
            double one = HoldMath.drinkPerBody(5.0D, rung, 1);
            double four = HoldMath.drinkPerBody(5.0D, rung, 4);
            assertTrue(four < one);
            assertEquals(one * 2.0D, four * 4.0D, 1.0E-9D);
        }
        assertEquals(HoldMath.drinkPerBody(5.0D, 1, 1), HoldMath.drinkPerBody(5.0D, 1, 0), 1.0E-9D);
    }

    @Test
    void aFullWellAlwaysPaysForTheHandThatDrinksIt() {
        // Half the price of the press a second is what holding costs; the rungs are priced 6, 8, 12, 16, 20.
        int[] upkeep = {3, 4, 6, 8, 10};
        for (int rung = 1; rung < KinesisLadder.RUNGS; rung++) {
            assertTrue(HoldMath.drinkPerBody(5.0D, rung, 1) > upkeep[rung], "rung " + rung + " drinks at a loss");
        }
    }

    @Test
    void theManaOfABodyWithoutAnyIsSmallAndBounded() {
        assertEquals(2, HoldMath.shadowMana(1.0D), "a chicken is no battery");
        assertEquals(10, HoldMath.shadowMana(20.0D));
        assertEquals(40, HoldMath.shadowMana(500.0D));
    }

    @Test
    void theLighterOfTwoPaysMoreForMeeting() {
        assertTrue(HoldMath.knockShare(0.5D, 4.0D) > 1.0D);
        assertTrue(HoldMath.knockShare(4.0D, 0.5D) < 1.0D);
        assertEquals(1.0D, HoldMath.knockShare(2.0D, 2.0D), 1.0E-9D);
        assertEquals(2.0D, HoldMath.knockShare(0.1D, 500.0D), 1.0E-9D);
        assertEquals(0.5D, HoldMath.knockShare(500.0D, 0.1D), 1.0E-9D);
    }
}
