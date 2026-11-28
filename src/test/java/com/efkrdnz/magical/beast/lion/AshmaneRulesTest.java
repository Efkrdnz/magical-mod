package com.efkrdnz.magical.beast.lion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.beast.BeastAge;
import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.magic.physics.SpellNature;
import org.junit.jupiter.api.Test;

class AshmaneRulesTest {
    private static final double EPS = 1e-9;

    @Test
    void theScaleStandsTheShoulderWhereTheDesignSays() {
        double[] shoulder = {1.0, 1.4, 2.0, 2.8, 3.8};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(shoulder[rank.ordinal()], AshmaneRules.scale(rank) * AshmaneRules.MODEL_SHOULDER, EPS);
        }
        assertEquals(1.0, AshmaneRules.scale(BeastRank.DIRE), EPS);
    }

    @Test
    void aHunterIsTheRankAsWritten() {
        double[] health = {40, 80, 150, 280, 500};
        double[] heavy = {6, 12, 20, 30, 45};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(health[rank.ordinal()], AshmaneRules.maxHealth(rank), EPS);
            assertEquals(heavy[rank.ordinal()], AshmaneRules.heavyHit(rank), EPS);
        }
    }

    @Test
    void itBurnsAndWaterDousesIt() {
        int fire = SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT);
        assertEquals(0.5, AshmaneRules.ELEMENT.factor(BeastRank.ELDER, fire, null), EPS);
        assertEquals(0.0, AshmaneRules.ELEMENT.factor(BeastRank.APEX, fire, null), EPS);
        assertEquals(1.5, AshmaneRules.ELEMENT.factor(BeastRank.APEX, SpellNature.LIQUID.bit(), null), EPS);
        // A spent mane keeps nothing of its fire, and water still bites.
        assertEquals(1.0, AshmaneRules.SPENT.factor(BeastRank.ANCIENT, fire, null), EPS);
        assertEquals(1.5, AshmaneRules.SPENT.factor(BeastRank.ANCIENT, SpellNature.LIQUID.bit(), null), EPS);
    }

    @Test
    void theManeFeedsItsFire() {
        assertEquals(6 * 0.5 * 0.5, AshmaneRules.fireHit(BeastRank.FERAL, BeastAge.PRIME, 0.5, 0), EPS);
        assertEquals(6 * 0.5 * 1.25, AshmaneRules.fireHit(BeastRank.FERAL, BeastAge.PRIME, 0.5, Mane.MAX), EPS);
    }

    @Test
    void eachRankAddsWhatTheDesignSays() {
        assertFalse(AshmaneRules.roars(BeastRank.FERAL));
        assertTrue(AshmaneRules.roars(BeastRank.DIRE));
        assertFalse(AshmaneRules.leaps(BeastRank.DIRE));
        assertTrue(AshmaneRules.leaps(BeastRank.ELDER));
        assertFalse(AshmaneRules.feedsOnGround(BeastRank.DIRE));
        assertTrue(AshmaneRules.feedsOnGround(BeastRank.ELDER));
        assertFalse(AshmaneRules.answersFire(BeastRank.ELDER));
        assertTrue(AshmaneRules.answersFire(BeastRank.ANCIENT));
        assertFalse(AshmaneRules.sunRoars(BeastRank.ANCIENT));
        assertTrue(AshmaneRules.sunRoars(BeastRank.APEX));
        assertTrue(AshmaneRules.heatField(BeastRank.APEX));
        assertEquals(3.0 + 3.8 / 1.4, AshmaneRules.heatRadius(BeastRank.APEX), EPS);
    }

    @Test
    void theTimingsMatchTheAnimations() {
        assertEquals(0.35 * 20, AshmaneRules.SWIPE_HIT, EPS);
        assertEquals(0.35 * 20, AshmaneRules.SPIT_RELEASE, EPS);
        assertEquals(0.5 * 20, AshmaneRules.ROAR_FROM, EPS);
        assertEquals(1.35 * 20, AshmaneRules.ROAR_UNTIL, EPS);
        assertEquals(0.65 * 20, AshmaneRules.LEAP_LAND, 0.5);
        assertEquals(0.3 * 20, AshmaneRules.ANSWER_TAKES, EPS);
        assertEquals(1.3 * 20, AshmaneRules.SUN_RING, EPS);
    }

    @Test
    void anAgeTradesBodyForFireAndNoTwoRanksOverlap() {
        for (BeastRank rank : BeastRank.values()) {
            double prime = AshmaneRules.maxHealth(rank, BeastAge.PRIME);
            for (BeastAge age : BeastAge.values()) {
                assertEquals(prime, AshmaneRules.maxHealth(rank, age) * age.damageRate(AshmaneRules.PHYSICAL_SHARE), 1e-6);
            }
        }
        BeastRank[] ranks = BeastRank.values();
        for (int r = 1; r < ranks.length; r++) {
            assertTrue(AshmaneRules.shoulder(ranks[r - 1], BeastAge.GRIZZLED) < AshmaneRules.shoulder(ranks[r], BeastAge.YEARLING));
        }
    }

    @Test
    void theRushRunsFromTheDireThroughAndPastTheQuarry() {
        assertFalse(AshmaneRules.rushes(BeastRank.FERAL));
        assertTrue(AshmaneRules.rushes(BeastRank.DIRE));
        assertEquals(16.0, AshmaneRules.rush(BeastRank.APEX), 1e-9);
        assertEquals(5.0 + AshmaneRules.RUSH_PIERCE, AshmaneRules.rushLength(BeastRank.ELDER, 5.0), 1e-9);
        assertEquals(12.0, AshmaneRules.rushLength(BeastRank.ELDER, 30.0), 1e-9);
    }
}
