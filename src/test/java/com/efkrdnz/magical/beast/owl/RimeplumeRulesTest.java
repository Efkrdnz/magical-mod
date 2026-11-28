package com.efkrdnz.magical.beast.owl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.magic.physics.SpellNature;
import org.junit.jupiter.api.Test;

class RimeplumeRulesTest {
    private static final double EPS = 1e-9;

    @Test
    void theScaleStandsTheHeadWhereThePlanSays() {
        double[] height = {0.9, 1.2, 1.7, 2.4, 3.3};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(height[rank.ordinal()], RimeplumeRules.scale(rank) * RimeplumeRules.MODEL_HEIGHT, EPS);
        }
        assertEquals(1.7, RimeplumeRules.scale(BeastRank.APEX), 0.01);
    }

    @Test
    void aStalkerIsFrailAndHitsHard() {
        double[] health = {24, 48, 90, 168, 300};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(health[rank.ordinal()], RimeplumeRules.maxHealth(rank), EPS);
        }
        assertEquals(7.8, RimeplumeRules.heavyHit(BeastRank.FERAL), EPS);
        assertEquals(58.5, RimeplumeRules.heavyHit(BeastRank.APEX), EPS);
    }

    @Test
    void coldIsResistedAndHeatBites() {
        assertEquals(0.5, RimeplumeRules.ELEMENT.factor(BeastRank.ELDER, SpellNature.COLD.bit(), null), EPS);
        assertEquals(0.0, RimeplumeRules.ELEMENT.factor(BeastRank.APEX, SpellNature.COLD.bit(), null), EPS);
        assertEquals(1.5, RimeplumeRules.ELEMENT.factor(BeastRank.FERAL, SpellNature.HEAT.bit(), null), EPS);
    }

    @Test
    void aFeralOnlySlowsAndTheRestFreeze() {
        assertFalse(RimeplumeRules.freezes(BeastRank.FERAL));
        assertEquals(RimeplumeRules.FERAL_CHILL_CAP, RimeplumeRules.chillCap(BeastRank.FERAL), EPS);
        for (BeastRank rank : BeastRank.values()) {
            if (rank != BeastRank.FERAL) {
                assertTrue(RimeplumeRules.freezes(rank), rank.name());
            }
        }
        // Frozen in four seconds at the Feral's rate, two at the Apex's.
        assertEquals(1.0 / 80, RimeplumeRules.chillRate(BeastRank.FERAL, BeastAge.PRIME), EPS);
        assertEquals(1.0 / 40, RimeplumeRules.chillRate(BeastRank.APEX, BeastAge.PRIME), EPS);
        assertTrue(RimeplumeRules.chillRate(BeastRank.ELDER, BeastAge.GRIZZLED) > RimeplumeRules.chillRate(BeastRank.ELDER, BeastAge.PRIME));
    }

    @Test
    void theKitOpensRankByRank() {
        assertFalse(RimeplumeRules.volleys(BeastRank.FERAL));
        assertEquals(3, RimeplumeRules.quills(BeastRank.DIRE));
        assertEquals(7, RimeplumeRules.quills(BeastRank.APEX));
        assertFalse(RimeplumeRules.rimes(BeastRank.DIRE));
        assertTrue(RimeplumeRules.rimes(BeastRank.ELDER));
        assertTrue(RimeplumeRules.screeches(BeastRank.ELDER));
        assertFalse(RimeplumeRules.wingEyes(BeastRank.ELDER));
        assertTrue(RimeplumeRules.snaps(BeastRank.ANCIENT));
        assertFalse(RimeplumeRules.deadStillness(BeastRank.ANCIENT));
        assertTrue(RimeplumeRules.deadStillness(BeastRank.APEX));
    }

    @Test
    void aBodyIsSlowedByItsChillAndAlmostStoppedFrozen() {
        assertEquals(0.0, RimeplumeRules.slow(0.0), EPS);
        assertEquals(0.3, RimeplumeRules.slow(0.5), EPS);
        assertEquals(RimeplumeRules.SLOW_FROZEN, RimeplumeRules.slow(1.0), EPS);
        assertTrue(RimeplumeRules.slow(RimeplumeRules.FERAL_CHILL_CAP) < RimeplumeRules.SLOW_FROZEN);
    }

    @Test
    void theEventsSitInsideTheirAnimations() {
        assertTrue(RimeplumeRules.SWOOP_STRIKE < RimeplumeRules.SWOOP_TICKS);
        assertTrue(RimeplumeRules.STILLNESS_FREEZE < RimeplumeRules.STILLNESS_TICKS);
        assertTrue(RimeplumeRules.WING_EYES_FROM < RimeplumeRules.WING_EYES_UNTIL);
        assertTrue(RimeplumeRules.STILL_FOR < RimeplumeRules.STILLNESS_FREEZE, "a body warned at the rise can still be caught standing");
    }

    @Test
    void frostfallOpensAtTheElderAndTheApexSendsThreeRings() {
        assertFalse(RimeplumeRules.frostfalls(BeastRank.DIRE));
        assertTrue(RimeplumeRules.frostfalls(BeastRank.ELDER));
        assertEquals(1, RimeplumeRules.novaRings(BeastRank.ANCIENT));
        assertEquals(3, RimeplumeRules.novaRings(BeastRank.APEX));
        assertEquals(10.0, RimeplumeRules.novaRadius(BeastRank.APEX, BeastAge.PRIME), EPS);
        assertEquals(20.0, RimeplumeRules.ringRadius(10.0, 2), EPS);
        assertEquals(0.0, RimeplumeRules.novaFront(8.0, 0), EPS);
        assertEquals(8.0, RimeplumeRules.novaFront(8.0, RimeplumeRules.NOVA_FRONT), EPS);
        assertTrue(RimeplumeRules.novaFront(8.0, RimeplumeRules.NOVA_FRONT / 2.0) > 4.0, "the front eases out");
    }

    @Test
    void theGlareSweepsItsArcThroughTheQuarry() {
        assertFalse(RimeplumeRules.glares(BeastRank.ELDER));
        assertTrue(RimeplumeRules.glares(BeastRank.ANCIENT));
        assertEquals(RimeplumeRules.GLARE_NEAR, RimeplumeRules.glareReach(0.5), EPS);
        assertEquals(10.0, RimeplumeRules.glareReach(8.0), EPS);
        assertEquals(RimeplumeRules.GLARE_FAR, RimeplumeRules.glareReach(40.0), EPS);
        assertEquals(-50.0, RimeplumeRules.glareYaw(-50.0, 1, 0), EPS);
        assertEquals(0.0, RimeplumeRules.glareYaw(-50.0, 1, RimeplumeRules.GLARE_SWEEP / 2.0), EPS);
        assertEquals(50.0, RimeplumeRules.glareYaw(-50.0, 1, 999), EPS);
        assertEquals(-150.0, RimeplumeRules.glareYaw(-50.0, -1, 999), EPS);
    }

    @Test
    void anIceSpikeRisesStandsAndSinks() {
        assertEquals(0.0, RimeplumeRules.iceSpike(-1), EPS);
        assertEquals(0.5, RimeplumeRules.iceSpike(1), EPS);
        assertEquals(1.0, RimeplumeRules.iceSpike(10), EPS);
        assertEquals(0.5, RimeplumeRules.iceSpike(2 + RimeplumeRules.SPIKE_HOLD + RimeplumeRules.SPIKE_SINK / 2.0), EPS);
        assertEquals(0.0, RimeplumeRules.iceSpike(200), EPS);
    }
}
