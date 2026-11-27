package com.efkrdnz.magical.beast.bear;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.magic.physics.SpellNature;
import org.junit.jupiter.api.Test;

class IroncladRulesTest {
    private static final double EPS = 1e-9;

    @Test
    void theScaleStandsTheBackWhereTheDesignSays() {
        double[] back = {1.3, 1.8, 2.6, 3.8, 5.5};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(back[rank.ordinal()], IroncladRules.scale(rank) * IroncladRules.MODEL_BACK, EPS);
        }
        assertEquals(5.5 / 1.9, IroncladRules.scale(BeastRank.APEX), EPS);
    }

    @Test
    void aBruteIsOnePointSixTheHealthAndOnePointTwoTheHit() {
        double[] health = {64, 128, 240, 448, 800};
        double[] heavy = {7.2, 14.4, 24, 36, 54};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(health[rank.ordinal()], IroncladRules.maxHealth(rank), EPS);
            assertEquals(heavy[rank.ordinal()], IroncladRules.heavyHit(rank), EPS);
        }
    }

    @Test
    void itStandsOnTheGroundAndHasNoWeakness() {
        assertEquals(0.0, IroncladRules.ELEMENT.factor(BeastRank.APEX, SpellNature.GROUNDED.bit(), null), EPS);
        assertEquals(0.75, IroncladRules.ELEMENT.factor(BeastRank.DIRE, SpellNature.GROUNDED.bit(), null), EPS);
        for (SpellNature nature : SpellNature.values()) {
            if (nature != SpellNature.GROUNDED && nature != SpellNature.MYTHIC) {
                assertEquals(1.0, IroncladRules.ELEMENT.factor(BeastRank.FERAL, nature.bit(), null), EPS, nature.name());
            }
        }
    }

    @Test
    void anAgeTradesBodyForRuleAndKeepsTheBearAsDangerous() {
        // Health times damage rate is the Prime's at every age.
        for (BeastRank rank : BeastRank.values()) {
            double prime = IroncladRules.maxHealth(rank, BeastAge.PRIME);
            for (BeastAge age : BeastAge.values()) {
                double rate = age.damageRate(IroncladRules.PHYSICAL_SHARE);
                assertEquals(prime, IroncladRules.maxHealth(rank, age) * rate, 1e-6);
            }
        }
        // A Yearling bear hits 15% harder and 10% sooner: a quarter more damage a second, so less hide.
        assertEquals(0.75 * 1.15 / 0.9 + 0.25 * 0.85 / 1.1, BeastAge.YEARLING.damageRate(IroncladRules.PHYSICAL_SHARE), EPS);
        assertEquals(0.868, IroncladRules.maxHealth(BeastRank.FERAL, BeastAge.YEARLING) / 64.0, 1e-3);
        assertEquals(1.112, IroncladRules.maxHealth(BeastRank.FERAL, BeastAge.GRIZZLED) / 64.0, 1e-3);
    }

    @Test
    void noTwoRanksOverlapInSizeAtAnyAge() {
        BeastRank[] ranks = BeastRank.values();
        for (int r = 1; r < ranks.length; r++) {
            assertTrue(IroncladRules.back(ranks[r - 1], BeastAge.GRIZZLED) < IroncladRules.back(ranks[r], BeastAge.YEARLING),
                    ranks[r].name());
        }
    }

    @Test
    void eachRankAddsWhatTheDesignSays() {
        assertFalse(IroncladRules.charges(BeastRank.FERAL));
        assertTrue(IroncladRules.charges(BeastRank.DIRE));
        assertFalse(IroncladRules.throwsRing(BeastRank.DIRE));
        assertTrue(IroncladRules.throwsRing(BeastRank.ELDER));
        assertFalse(IroncladRules.wallCracksHead(BeastRank.DIRE));
        assertTrue(IroncladRules.wallCracksHead(BeastRank.ELDER));
        assertFalse(IroncladRules.storesMagic(BeastRank.ELDER));
        assertTrue(IroncladRules.storesMagic(BeastRank.ANCIENT));
        assertTrue(IroncladRules.turnsBack(BeastRank.ANCIENT));
        assertEquals(0.0, IroncladRules.storeCap(BeastRank.ELDER), EPS);
        assertEquals(72.0, IroncladRules.storeCap(BeastRank.ANCIENT), EPS);
        assertFalse(IroncladRules.ironfalls(BeastRank.ANCIENT));
        assertTrue(IroncladRules.ironfalls(BeastRank.APEX));
        assertTrue(IroncladRules.throwsPlates(BeastRank.APEX));
        // The Apex rears for a second only.
        assertEquals(IroncladRules.SLAM_TICKS, IroncladRules.slamTicks(BeastRank.ANCIENT));
        assertEquals(22, IroncladRules.slamTicks(BeastRank.APEX));
        assertEquals(14, IroncladRules.slamAt(BeastRank.APEX));
    }

    @Test
    void theTimingsMatchTheAnimations() {
        assertEquals(0.45 * 20, IroncladRules.SWIPE_HIT, EPS);
        assertEquals(1.25 * 20, IroncladRules.SLAM_AT, EPS);
        assertEquals(0.7 * 20, IroncladRules.QUICK_SLAM_AT, EPS);
        assertEquals(1.15 * 20, IroncladRules.IRONFALL_LAND, EPS);
        assertEquals(0.5 * 20, IroncladRules.SHAKE_RELEASE, EPS);
        assertTrue(IroncladRules.IRONFALL_PLATES_LAND < IroncladRules.IRONFALL_LAND, "every plate lands before it does");
        assertTrue(IroncladRules.CORPSE_TICKS > 40);
    }

    @Test
    void stepHeightGrowsWithTheBear() {
        double[] step = {0.6, 1.0, 1.0, 1.5, 2.0};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(step[rank.ordinal()], IroncladRules.stepHeight(rank), EPS);
        }
    }

    @Test
    void theFaultLineOpensFromTheElderAndBurstsFromTheAncient() {
        assertFalse(IroncladRules.faults(BeastRank.DIRE));
        assertEquals(14.0, IroncladRules.fault(BeastRank.ELDER), EPS);
        assertEquals(24.0, IroncladRules.fault(BeastRank.APEX), EPS);
        assertFalse(IroncladRules.faultBursts(BeastRank.ELDER));
        assertTrue(IroncladRules.faultBursts(BeastRank.ANCIENT));
        assertEquals(14, IroncladRules.faultTicks(14.0));
    }

    @Test
    void aSpikeRisesHoldsAndSinks() {
        assertEquals(0.0, IroncladRules.spike(-1), EPS);
        assertEquals(0.0, IroncladRules.spike(0), EPS);
        assertEquals(1.0, IroncladRules.spike(3), EPS);
        assertEquals(1.0, IroncladRules.spike(3 + IroncladRules.FAULT_HOLD - 0.5), EPS);
        assertEquals(0.5, IroncladRules.spike(3 + IroncladRules.FAULT_HOLD + IroncladRules.FAULT_SINK * 0.5), EPS);
        assertEquals(0.0, IroncladRules.spike(100), EPS);
    }
}
