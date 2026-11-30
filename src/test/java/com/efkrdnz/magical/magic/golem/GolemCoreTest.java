package com.efkrdnz.magical.magic.golem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import org.junit.jupiter.api.Test;

class GolemCoreTest {

    @Test
    void everyAttributeHasANature() {
        assertTrue(GolemNature.complete(), "an attribute has no golem nature");
    }

    @Test
    void theRanksAreTheFormulas() {
        GolemRank one = GolemRank.of(1);
        GolemRank five = GolemRank.of(5);
        assertEquals(60.0F, one.health());
        assertEquals(960.0F, five.health());
        assertEquals(8.0F, one.melee());
        assertEquals(28.0F, five.melee());
        assertEquals(1.0F, one.scale(), 1.0E-6F);
        assertEquals(2.2F, five.scale(), 1.0E-6F);
        assertEquals(1.0F, five.knockbackResistance(), 1.0E-6F);
        assertEquals(GolemRank.MAX, GolemRank.of(99).rank());
        assertEquals(GolemRank.MIN, GolemRank.of(-3).rank());
    }

    @Test
    void everyNumberGrowsWithRankAndEveryClockShrinks() {
        for (int r = GolemRank.MIN; r < GolemRank.MAX; r++) {
            GolemRank a = GolemRank.of(r);
            GolemRank b = GolemRank.of(r + 1);
            assertTrue(b.health() > a.health());
            assertTrue(b.melee() > a.melee());
            assertTrue(b.armor() >= a.armor());
            assertTrue(b.scale() > a.scale());
            assertTrue(b.experience() > a.experience());
            assertTrue(b.slamCooldown() < a.slamCooldown());
            assertTrue(b.boltCooldown() < a.boltCooldown());
            assertTrue(b.boltRange() > a.boltRange());
            for (MagicAttribute attribute : MagicAttribute.values()) {
                assertTrue(b.slam(attribute, true).power() > a.slam(attribute, true).power());
                assertTrue(b.slam(attribute, true).radius() > a.slam(attribute, true).radius());
                assertTrue(b.death(attribute, true).destruction() > a.death(attribute, true).destruction());
                assertTrue(b.death(attribute, true).visualSize() > a.death(attribute, true).visualSize());
            }
        }
    }

    @Test
    void noGriefingMeansNoCraterAndABoltNeverDigs() {
        for (int r = GolemRank.MIN; r <= GolemRank.MAX; r++) {
            GolemRank rank = GolemRank.of(r);
            for (MagicAttribute attribute : MagicAttribute.values()) {
                assertEquals(0.0F, rank.slam(attribute, false).destruction());
                assertEquals(0.0F, rank.death(attribute, false).destruction());
                assertEquals(0.0F, rank.bolt(attribute).destruction());
                BlastSpec death = rank.death(attribute, true);
                assertTrue(death.power() <= BlastSpec.MAX_POWER && death.radius() <= BlastSpec.MAX_RADIUS);
            }
        }
    }

    @Test
    void theSlamReachesAtLeastAsFarAsItDecidesToSlam() {
        for (int r = GolemRank.MIN; r <= GolemRank.MAX; r++) {
            GolemRank rank = GolemRank.of(r);
            assertTrue(rank.slam(MagicAttribute.ARCANE, false).radius() >= rank.slamReach(),
                    "rank " + r + " slams at what its slam cannot reach");
        }
    }

    @Test
    void resistanceIsTheCounterWheelReadFromTheGolemsSide() {
        assertEquals(GolemResistance.WEAK, GolemResistance.factor(MagicAttribute.FIRE, MagicAttribute.WATER));
        assertEquals(GolemResistance.WEAK, GolemResistance.factor(MagicAttribute.WATER, MagicAttribute.FIRE));
        assertEquals(GolemResistance.OWN, GolemResistance.factor(MagicAttribute.FIRE, MagicAttribute.FIRE));
        assertEquals(GolemResistance.WEAK, GolemResistance.factor(MagicAttribute.DARK, MagicAttribute.DIVINE));
        assertEquals(GolemResistance.WEAK, GolemResistance.factor(MagicAttribute.PRIMORDIAL, MagicAttribute.DIVINE));
        assertEquals(GolemResistance.RESISTED, GolemResistance.factor(MagicAttribute.DIVINE, MagicAttribute.BLOOD));
        assertEquals(GolemResistance.RESISTED, GolemResistance.factor(MagicAttribute.SWORD, MagicAttribute.ELDRITCH));
        assertEquals(1.0F, GolemResistance.factor(MagicAttribute.FIRE, MagicAttribute.SOUL));
        assertEquals(GolemNature.of(MagicAttribute.PRIMORDIAL).physical(), GolemResistance.factor(MagicAttribute.PRIMORDIAL, null));
    }

    @Test
    void everyGolemHasAWeaknessOrNoneAndNothingIsImmune() {
        for (MagicAttribute golem : MagicAttribute.values()) {
            for (MagicAttribute incoming : MagicAttribute.values()) {
                float f = GolemResistance.factor(golem, incoming);
                assertTrue(f > 0.0F && f <= GolemResistance.WEAK, golem + " <- " + incoming + " = " + f);
                assertEquals(incoming.counters(golem) && incoming != golem, f == GolemResistance.WEAK,
                        golem + " <- " + incoming + ": weakness must be exactly the wheel's");
            }
            float physical = GolemResistance.factor(golem, null);
            assertTrue(physical > 0.0F && physical <= 1.0F);
        }
    }
}
