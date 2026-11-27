package com.efkrdnz.magical.beast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.MagicSchool;
import com.efkrdnz.magical.magic.physics.SpellNature;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BeastRankTest {
    private static final double EPS = 1e-9;

    @Test
    void ranksAreNumberedOneToFiveAndClamp() {
        assertEquals(BeastRank.FERAL, BeastRank.of(1));
        assertEquals(BeastRank.APEX, BeastRank.of(5));
        assertEquals(BeastRank.FERAL, BeastRank.of(0));
        assertEquals(BeastRank.APEX, BeastRank.of(9));
        for (BeastRank rank : BeastRank.values()) {
            assertEquals(rank, BeastRank.of(rank.number()));
        }
    }

    @Test
    void theTableIsTheDesignTable() {
        double[] health = {40, 80, 150, 280, 500};
        double[] heavy = {6, 12, 20, 30, 45};
        int[] warn = {30, 24, 20, 16, 12};
        double[] resist = {0, 0.25, 0.5, 0.75, 1.0};
        double[] holds = {1, 1, 0.5, 0.25, 0};
        for (BeastRank rank : BeastRank.values()) {
            int i = rank.ordinal();
            assertEquals(health[i], rank.baseHealth(), EPS);
            assertEquals(heavy[i], rank.baseHeavyHit(), EPS);
            assertEquals(warn[i], rank.warningTicks());
            assertEquals(resist[i], rank.resist(), EPS);
            assertEquals(holds[i], rank.holds(), EPS);
        }
    }

    @Test
    void everyRankIsStrongerThanTheOneBelow() {
        BeastRank[] all = BeastRank.values();
        for (int i = 1; i < all.length; i++) {
            assertTrue(all[i].baseHealth() > all[i - 1].baseHealth());
            assertTrue(all[i].baseHeavyHit() > all[i - 1].baseHeavyHit());
            assertTrue(all[i].speed() >= all[i - 1].speed());
            assertTrue(all[i].warningTicks() < all[i - 1].warningTicks(), "a higher rank warns for less");
        }
    }

    @Test
    void holdsShrinkAndTheApexSitsThroughNone() {
        assertEquals(200, BeastRank.DIRE.holdTicks(200));
        assertEquals(100, BeastRank.ELDER.holdTicks(200));
        assertEquals(50, BeastRank.ANCIENT.holdTicks(200));
        assertEquals(0, BeastRank.APEX.holdTicks(200));
    }

    @Test
    void onlyTheAncientAndApexReactAndOnlyTheApexIsApex() {
        assertFalse(BeastRank.ELDER.reacts());
        assertTrue(BeastRank.ANCIENT.reacts());
        assertTrue(BeastRank.APEX.reacts());
        assertFalse(BeastRank.ANCIENT.isApex());
        assertTrue(BeastRank.APEX.isApex());
    }

    @Test
    void rolesMultiplyTheBase() {
        assertEquals(20, BeastRole.PACK.health(BeastRank.FERAL), EPS);
        assertEquals(250, BeastRole.PACK.health(BeastRank.APEX), EPS);
        assertEquals(31.5, BeastRole.PACK.heavyHit(BeastRank.APEX), EPS);
        assertEquals(800, BeastRole.BRUTE.health(BeastRank.APEX), EPS);
        assertEquals(54, BeastRole.BRUTE.heavyHit(BeastRank.APEX), EPS);
    }

    @Test
    void anElementIsCutByRankAndAveragedOverNatures() {
        BeastElement fire = BeastElement.of(SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT),
                SpellNature.LIQUID.bit());
        int burn = SpellNature.mask(SpellNature.COMBUSTION, SpellNature.HEAT);
        assertEquals(1.0, fire.factor(BeastRank.FERAL, burn, MagicSchool.FIRE), EPS);
        assertEquals(0.5, fire.factor(BeastRank.ELDER, burn, MagicSchool.FIRE), EPS);
        assertEquals(0.0, fire.factor(BeastRank.APEX, burn, MagicSchool.FIRE), EPS);
        assertTrue(fire.immune(BeastRank.APEX, burn, null));
        int half = SpellNature.mask(SpellNature.COMBUSTION, SpellNature.KINETIC);
        assertEquals(0.5, fire.factor(BeastRank.APEX, half, null), EPS, "averaged, as the Space laws average");
        assertEquals(1.5, fire.factor(BeastRank.APEX, SpellNature.LIQUID.bit(), null), EPS, "weakness never shrinks");
        assertEquals(1.5, fire.factor(BeastRank.FERAL, SpellNature.LIQUID.bit(), null), EPS);
        assertEquals(1.0, fire.factor(BeastRank.APEX, 0, null), EPS, "a bite has no nature");
    }

    @Test
    void mythicAnswersOnlyToSchools() {
        BeastElement soul = new BeastElement(0, Set.of(MagicSchool.SOUL), 0, Set.of(MagicSchool.LIGHT));
        int mythic = SpellNature.MYTHIC.bit();
        assertEquals(0.0, soul.factor(BeastRank.APEX, mythic, MagicSchool.SOUL), EPS);
        assertEquals(1.0, soul.factor(BeastRank.APEX, mythic, MagicSchool.VOID), EPS);
        assertEquals(1.5, soul.factor(BeastRank.APEX, mythic, MagicSchool.LIGHT), EPS);
        assertEquals(1.0, soul.factor(BeastRank.APEX, mythic, null), EPS);
    }
}
