package com.efkrdnz.magical.beast.wolf;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.beast.BeastRank;
import com.efkrdnz.magical.magic.MagicSchool;
import com.efkrdnz.magical.magic.physics.SpellNature;
import org.junit.jupiter.api.Test;

class ThunderhornRulesTest {
    private static final double EPS = 1e-9;

    @Test
    void theScaleStandsTheShoulderWhereTheDesignSays() {
        double[] shoulder = {0.8, 1.1, 1.6, 2.3, 3.2};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(shoulder[rank.ordinal()], ThunderhornRules.scale(rank) * ThunderhornRules.MODEL_SHOULDER, EPS);
        }
        assertEquals(0.8 / 1.5, ThunderhornRules.scale(BeastRank.FERAL), EPS);
        assertEquals(3.2 / 1.5, ThunderhornRules.scale(BeastRank.APEX), EPS);
    }

    @Test
    void aPackWolfIsHalfTheHealthAndSevenTenthsTheHit() {
        double[] health = {20, 40, 75, 140, 250};
        double[] heavy = {4.2, 8.4, 14, 21, 31.5};
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(health[rank.ordinal()], ThunderhornRules.maxHealth(rank), EPS);
            assertEquals(heavy[rank.ordinal()], ThunderhornRules.heavyHit(rank), EPS);
        }
        assertEquals(31.5, ThunderhornRules.hit(BeastRank.APEX, ThunderhornRules.STRIKE_SHARE), EPS);
    }

    @Test
    void itResistsLightningAndFireAndFallsToTheGround() {
        int bolt = SpellNature.PLASMA.bit();
        int fire = SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT);
        assertEquals(1.0, ThunderhornRules.ELEMENT.factor(BeastRank.FERAL, bolt, null), EPS);
        assertEquals(0.25, ThunderhornRules.ELEMENT.factor(BeastRank.ANCIENT, bolt, null), EPS);
        assertTrue(ThunderhornRules.ELEMENT.immune(BeastRank.APEX, bolt, null));
        assertTrue(ThunderhornRules.ELEMENT.immune(BeastRank.APEX, fire, MagicSchool.FIRE));
        assertEquals(1.5, ThunderhornRules.ELEMENT.factor(BeastRank.APEX, SpellNature.GROUNDED.bit(), null), EPS);
    }

    @Test
    void aRankAddsAMove() {
        assertEquals(1, ThunderhornRules.bolts(BeastRank.FERAL));
        assertEquals(2, ThunderhornRules.bolts(BeastRank.DIRE));
        assertEquals(1, ThunderhornRules.strikes(BeastRank.FERAL));
        assertEquals(3, ThunderhornRules.strikes(BeastRank.DIRE));
        assertFalse(ThunderhornRules.dashes(BeastRank.FERAL));
        assertEquals(6, ThunderhornRules.dash(BeastRank.DIRE), EPS);
        assertEquals(10, ThunderhornRules.dash(BeastRank.ELDER), EPS);
        assertEquals(0, ThunderhornRules.trailTicks(BeastRank.DIRE));
        assertEquals(40, ThunderhornRules.trailTicks(BeastRank.ELDER));
        assertEquals(60, ThunderhornRules.trailTicks(BeastRank.ANCIENT));
        assertFalse(ThunderhornRules.arcs(BeastRank.DIRE));
        assertTrue(ThunderhornRules.arcs(BeastRank.ELDER));
        assertEquals(3, ThunderhornRules.chain(BeastRank.ANCIENT));
        assertEquals(6, ThunderhornRules.chain(BeastRank.APEX));
        assertTrue(ThunderhornRules.chainReturns(BeastRank.APEX));
        assertEquals(1, ThunderhornRules.dodgesInARow(BeastRank.ANCIENT));
        assertEquals(4, ThunderhornRules.dodgesInARow(BeastRank.APEX));
        assertTrue(ThunderhornRules.zigzags(BeastRank.APEX));
        assertFalse(ThunderhornRules.dashes(BeastRank.APEX), "the apex steps as lightning instead");
        assertFalse(ThunderhornRules.meltsRods(BeastRank.ELDER));
        assertTrue(ThunderhornRules.meltsRods(BeastRank.ANCIENT));
    }

    @Test
    void theApexHasRoomForFourDodgesInARow() {
        assertTrue(ThunderhornRules.hornLevels(BeastRank.APEX) >= ThunderhornRules.dodgesInARow(BeastRank.APEX));
        for (BeastRank rank : BeastRank.values()) {
            assertTrue(ThunderhornRules.hornLevels(rank) >= 1, "every rank has a gauge to spend");
        }
    }

    @Test
    void theAuraGrowsWithRankAndIsTheGaugeFromAfar() {
        assertEquals(0.0, ThunderhornRules.aura(BeastRank.DIRE, 4), EPS, "no aura below the Elder");
        assertEquals(0.35, ThunderhornRules.aura(BeastRank.ELDER, 4), EPS);
        assertEquals(0.7, ThunderhornRules.aura(BeastRank.ANCIENT, 5), EPS);
        assertEquals(1.0, ThunderhornRules.aura(BeastRank.APEX, 6), EPS);
        assertEquals(0.0, ThunderhornRules.aura(BeastRank.APEX, 0), EPS, "dark horns, no aura");
        assertEquals(0.25 + 0.75 / 6.0, ThunderhornRules.aura(BeastRank.APEX, 1), EPS, "one level left: a quarter and its share");
        for (BeastRank rank : BeastRank.values()) {
            for (int c = 1; c <= ThunderhornRules.hornLevels(rank); c++) {
                assertTrue(ThunderhornRules.aura(rank, c) >= ThunderhornRules.aura(rank, c - 1), "the aura never brightens as horns go out");
            }
        }
    }

    @Test
    void fromTheElderTheyStreakFurtherAndMoreOftenByRank() {
        assertFalse(ThunderhornRules.streaks(BeastRank.DIRE));
        assertEquals(6, ThunderhornRules.streak(BeastRank.ELDER), EPS);
        assertTrue(ThunderhornRules.streakCooldown(BeastRank.ANCIENT) < ThunderhornRules.streakCooldown(BeastRank.ELDER));
        assertEquals(8, ThunderhornRules.streak(BeastRank.ANCIENT), EPS);
        assertEquals(12, ThunderhornRules.streak(BeastRank.APEX), EPS);
        assertTrue(ThunderhornRules.streakCooldown(BeastRank.APEX) < ThunderhornRules.streakCooldown(BeastRank.ANCIENT));
        assertTrue(ThunderhornRules.streak(BeastRank.APEX) / ThunderhornRules.STREAK_LEG <= 5, "a streak is over in five legs");
    }

    @Test
    void noTwoRanksOverlapInSizeAtAnyAge() {
        BeastRank[] ranks = BeastRank.values();
        for (int i = 1; i < ranks.length; i++) {
            double biggestBelow = ThunderhornRules.shoulder(ranks[i - 1], com.efkrdnz.magical.beast.BeastAge.GRIZZLED);
            double smallestHere = ThunderhornRules.shoulder(ranks[i], com.efkrdnz.magical.beast.BeastAge.YEARLING);
            assertTrue(smallestHere > biggestBelow, ranks[i] + " " + smallestHere + " vs " + biggestBelow);
        }
    }

    @Test
    void anAgeTradesBodyForRuleAtThePrimesThreat() {
        var young = com.efkrdnz.magical.beast.BeastAge.YEARLING;
        var old = com.efkrdnz.magical.beast.BeastAge.GRIZZLED;
        assertEquals(79.0, ThunderhornRules.maxHealth(BeastRank.ELDER, young), 0.05);
        assertEquals(68.1, ThunderhornRules.maxHealth(BeastRank.ELDER, old), 0.05);
        assertEquals(75.0, ThunderhornRules.maxHealth(BeastRank.ELDER, com.efkrdnz.magical.beast.BeastAge.PRIME), EPS);
        assertTrue(ThunderhornRules.physicalHit(BeastRank.ELDER, young, 0.5) > ThunderhornRules.physicalHit(BeastRank.ELDER, old, 0.5));
        assertTrue(ThunderhornRules.spellHit(BeastRank.ELDER, old, 0.6) > ThunderhornRules.spellHit(BeastRank.ELDER, young, 0.6));
        assertTrue(ThunderhornRules.relightTicks(BeastRank.ELDER, old) < ThunderhornRules.relightTicks(BeastRank.ELDER, young));
        assertTrue(ThunderhornRules.streakCooldown(BeastRank.ELDER, young) < ThunderhornRules.streakCooldown(BeastRank.ELDER, old));
        assertEquals(ThunderhornRules.BITE_SHARE, ThunderhornRules.physicalHit(BeastRank.FERAL, com.efkrdnz.magical.beast.BeastAge.PRIME, 0.5) / ThunderhornRules.heavyHit(BeastRank.FERAL), EPS);
    }

    @Test
    void zigzagLegsRunThreeToFive() {
        assertEquals(3, ThunderhornRules.zigzagLegs(0.0));
        assertEquals(4, ThunderhornRules.zigzagLegs(0.5));
        assertEquals(5, ThunderhornRules.zigzagLegs(0.999));
    }

    @Test
    void stepHeightGrowsWithTheBody() {
        assertEquals(0.6, ThunderhornRules.stepHeight(BeastRank.FERAL), EPS);
        assertEquals(1.5, ThunderhornRules.stepHeight(BeastRank.APEX), EPS);
    }

    @Test
    void theHornsGoDarkFromTheTip() {
        // the Feral's one horn, three segments over three levels
        assertEquals(3, HornGauge.litSegments(3, 3, 3));
        assertEquals(1, HornGauge.litSegments(3, 1, 3));
        assertTrue(HornGauge.lit(3, 1, 3, 1));
        assertFalse(HornGauge.lit(3, 1, 3, 2));
        assertEquals(0, HornGauge.litSegments(3, 0, 3));
        // the Apex's centre horn keeps its share of six levels
        int[] centre = new int[7];
        for (int c = 0; c <= 6; c++) {
            centre[c] = HornGauge.litSegments(6, c, 3);
        }
        assertArrayEquals(new int[]{0, 1, 1, 2, 2, 3, 3}, centre);
        assertEquals(6, HornGauge.litSegments(6, 9, 6), "never more than the horn");
    }

    @Test
    void hornBonesAreReadByName() {
        assertArrayEquals(new int[]{5, 2}, HornGauge.parse("horn_5_left_2_tine"));
        assertArrayEquals(new int[]{1, 3}, HornGauge.parse("horn_1_c_3"));
        assertArrayEquals(new int[]{4, 5}, HornGauge.parse("horn_4_right_5"));
        assertNull(HornGauge.parse("horns_4"));
        assertNull(HornGauge.parse("head"));
        assertNull(HornGauge.parse("horn_4_right_x"));
    }

    @Test
    void theLanceRunsThroughOnceThenBackThenAsAStar() {
        assertEquals(0, ThunderhornRules.lancePasses(BeastRank.FERAL));
        assertFalse(ThunderhornRules.lances(BeastRank.FERAL));
        assertEquals(1, ThunderhornRules.lancePasses(BeastRank.DIRE));
        assertEquals(1, ThunderhornRules.lancePasses(BeastRank.ELDER));
        assertEquals(2, ThunderhornRules.lancePasses(BeastRank.ANCIENT));
        assertEquals(3, ThunderhornRules.lancePasses(BeastRank.APEX));
        assertEquals(180.0, ThunderhornRules.lanceTurn(BeastRank.ANCIENT), 1e-9);
        assertEquals(120.0, ThunderhornRules.lanceTurn(BeastRank.APEX), 1e-9);
        // Every pass is quicker than a sprint of the same length could ever be: a few ticks.
        assertEquals(4, ThunderhornRules.lanceTicks(12.0));
        assertEquals(1, ThunderhornRules.lanceTicks(0.0));
        assertEquals(1.0 + ThunderhornRules.LANCE_PIERCE, ThunderhornRules.lanceReach(1.2, 0.8), 1e-9);
        for (BeastRank rank : BeastRank.values()) {
            if (ThunderhornRules.lances(rank)) {
                assertTrue(ThunderhornRules.lanceRange(rank) >= 12.0);
            }
        }
    }

    @Test
    void onlyTheAncientAndTheApexFallFromTheSky() {
        assertFalse(ThunderhornRules.skyfalls(BeastRank.ELDER));
        assertTrue(ThunderhornRules.skyfalls(BeastRank.ANCIENT));
        assertTrue(ThunderhornRules.skyfalls(BeastRank.APEX));
        // It hangs at least as long as the rank warns, and the mark stops following before it lands.
        assertEquals(16, ThunderhornRules.skyfallHang(BeastRank.APEX));
        assertTrue(ThunderhornRules.skyfallHang(BeastRank.ANCIENT) > ThunderhornRules.SKYFALL_LOCK);
        assertTrue(ThunderhornRules.skyfallRadius(BeastRank.APEX, com.efkrdnz.magical.beast.BeastAge.PRIME)
                > ThunderhornRules.skyfallRadius(BeastRank.ANCIENT, com.efkrdnz.magical.beast.BeastAge.PRIME));
    }
}
