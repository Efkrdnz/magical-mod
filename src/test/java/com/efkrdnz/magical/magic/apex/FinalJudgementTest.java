package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Judgement's clock at a tempo and its damage as shares of D, on exact values. */
class FinalJudgementTest {
    private static final double EPS = 1.0E-9D;

    @Test
    void theClockAtTempoOneIsSixtyTenTwoHundredThirty() {
        FinalJudgement.Times t = FinalJudgement.DEFAULT;
        assertEquals(60, t.verdict());
        assertEquals(70, t.impact());
        assertEquals(270, t.sentenceEnd());
        assertEquals(300, t.total());
        assertEquals(50, t.counterFrom());
        assertEquals(62, t.counterUntil());
        assertEquals(40, t.lockUntil());
        assertEquals(120, t.frontTicks());
    }

    @Test
    void tempoShortensTheVerdictWithinItsBoundsAndNothingElseOfTheClock() {
        assertEquals(40, FinalJudgement.times(1.51D).verdict());
        assertEquals(38, FinalJudgement.times(1.6D).verdict());
        assertEquals(90, FinalJudgement.times(0.6D).verdict());
        FinalJudgement.Times fast = FinalJudgement.times(1.51D);
        assertEquals(fast.verdict() + FinalJudgement.DESCENT + FinalJudgement.SENTENCE + FinalJudgement.SILENCE, fast.total());
        assertEquals(79, fast.frontTicks());
    }

    @Test
    void theSealsLightFromTheTopDownAcrossTheVerdict() {
        FinalJudgement.Times t = FinalJudgement.DEFAULT;
        assertEquals(1, t.sealsLit(0));
        assertEquals(2, t.sealsLit(12));
        assertEquals(5, t.sealsLit(59));
        assertEquals(5, t.sealsLit(200));
        assertEquals(0, t.sealsLit(-1));
    }

    @Test
    void theDamageIsSharesOfD() {
        assertEquals(320.0D, FinalJudgement.impact(640.0D), EPS);
        assertEquals(24.0D, FinalJudgement.pulse(640.0D), EPS);
        assertEquals(51.2D, FinalJudgement.blast(640.0D, 1.0D), EPS);
        assertEquals(8.0D, FinalJudgement.heatDamage(640.0D, 1.0D, 0), EPS);
        assertEquals(8.0D * 2.2D, FinalJudgement.heatDamage(640.0D, 1.0D, 8), EPS);
        assertEquals(8.0D * 2.2D, FinalJudgement.heatDamage(640.0D, 1.0D, 30), EPS);
        assertEquals(40, FinalJudgement.pulses());
        assertEquals(320.0D + 40 * 24.0D, FinalJudgement.fullExposure(640.0D), EPS);
    }

    @Test
    void thePulsesAndHeatFallOnTheirBeats() {
        FinalJudgement.Times t = FinalJudgement.DEFAULT;
        assertFalse(t.pulseAt(70));
        assertTrue(t.pulseAt(75));
        assertTrue(t.pulseAt(270));
        assertFalse(t.pulseAt(275));
        assertTrue(t.heatAt(80));
        assertFalse(t.heatAt(85));
    }

    @Test
    void theCoreGrowsFromTenToTwelvePerHundred() {
        FinalJudgement.Times t = FinalJudgement.DEFAULT;
        assertEquals(10.0D, FinalJudgement.coreRadius(100.0D, t, 0), EPS);
        assertEquals(10.0D, FinalJudgement.coreRadius(100.0D, t, 70), EPS);
        assertEquals(11.0D, FinalJudgement.coreRadius(100.0D, t, 170), EPS);
        assertEquals(12.0D, FinalJudgement.coreRadius(100.0D, t, 270), EPS);
        assertEquals(18.0D, FinalJudgement.coreRadius(150.0D, t, 300), EPS);
    }

    @Test
    void theTopStandsFortyEightOverTheWorld() {
        assertEquals(367.0D, FinalJudgement.top(319), EPS);
    }

    @Test
    void theEditCapFollowsTheArea() {
        assertEquals(14000, FinalJudgement.editCap(100.0D));
        assertEquals(ApexScale.EDIT_CEILING, FinalJudgement.editCap(150.0D));
    }
}
