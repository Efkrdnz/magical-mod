package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The heat Judgement writes into the land: its falloff, its front, and the certain inner scar. */
class JudgementHeatTest {
    private static final double EPS = 1.0E-9D;

    @Test
    void theHeatIsWholeInTheCoreAndFallsAsTheSquareToTheRim() {
        assertEquals(1.0D, FinalJudgement.heat(0.0D, 10.0D, 100.0D), EPS);
        assertEquals(1.0D, FinalJudgement.heat(10.0D, 10.0D, 100.0D), EPS);
        assertEquals(0.25D, FinalJudgement.heat(55.0D, 10.0D, 100.0D), EPS);
        assertEquals(0.0D, FinalJudgement.heat(100.0D, 10.0D, 100.0D), EPS);
        assertEquals(0.0D, FinalJudgement.heat(140.0D, 10.0D, 100.0D), EPS);
        double last = 1.0D;
        for (double r = 10.0D; r <= 100.0D; r += 0.5D) {
            double h = FinalJudgement.heat(r, 10.0D, 100.0D);
            assertTrue(h <= last, "the heat rose at " + r);
            last = h;
        }
    }

    @Test
    void theFrontRunsFromTheCoreToTheRimOverOneHundredTwentyTicksAtTempoOne() {
        FinalJudgement.Times t = FinalJudgement.DEFAULT;
        assertEquals(0.0D, FinalJudgement.front(100.0D, 10.0D, t, 69), EPS);
        assertEquals(10.0D, FinalJudgement.front(100.0D, 10.0D, t, 70), EPS);
        assertEquals(55.0D, FinalJudgement.front(100.0D, 10.0D, t, 130), EPS);
        assertEquals(100.0D, FinalJudgement.front(100.0D, 10.0D, t, 190), EPS);
        assertEquals(100.0D, FinalJudgement.front(100.0D, 10.0D, t, 260), EPS);
    }

    @Test
    void theBlastRingRunsFourBlocksATick() {
        FinalJudgement.Times t = FinalJudgement.DEFAULT;
        assertTrue(FinalJudgement.blastReach(t, 69) < 0.0D);
        assertEquals(0.0D, FinalJudgement.blastReach(t, 70), EPS);
        assertEquals(100.0D, FinalJudgement.blastReach(t, 95), EPS);
    }

    @Test
    void grassInsideSixTenthsIsAllButCertainAndTheRestIsLeftToTheHeat() {
        assertEquals(FinalJudgement.GRASS_CERTAINTY, FinalJudgement.certainty(60.0D, 100.0D), EPS);
        assertEquals(0.0D, FinalJudgement.certainty(61.0D, 100.0D), EPS);
        // at 0.6R the heat is about 0.2, a weak scar, so the floor is what makes it read from above
        double heat = FinalJudgement.heat(60.0D, 10.0D, 100.0D);
        int scorched = 0;
        for (int i = 0; i < 1000; i++) {
            double roll = ApexNoise.roll(i, 64, 3, 9L);
            ApexHeat.Outcome outcome = ApexHeat.burn(ApexGround.GRASS, ApexNoise.patchy(heat, i, 3, 9L), roll,
                    FinalJudgement.certainty(60.0D, 100.0D));
            if (outcome == ApexHeat.Outcome.DIRT || outcome == ApexHeat.Outcome.COARSE_DIRT) {
                scorched++;
            }
        }
        assertTrue(scorched > 940, "the inner scar is patchy: " + scorched);
    }
}
