package com.efkrdnz.magical.magic.golem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.blast.BlastSpec;
import java.util.List;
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
        assertEquals(9.0F, one.melee());
        assertEquals(33.0F, five.melee());
        assertEquals(39.0F * 1.3F, GolemRank.of(6).melee(), 1.0E-4F);
        assertEquals(45.0F * 1.6F, GolemRank.of(7).melee(), 1.0E-4F);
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

    @Test
    void titansAreRanksSixAndSevenOfTwoAndThreeAttributesAndHalfAgainBigger() {
        assertTrue(!GolemRank.isTitan(GolemRank.COMMON_MAX) && GolemRank.isTitan(GolemRank.TITAN_MIN) && GolemRank.isTitan(GolemRank.MAX));
        assertEquals(1, GolemRank.of(GolemRank.COMMON_MAX).attributes());
        assertEquals(2, GolemRank.of(6).attributes());
        assertEquals(3, GolemRank.of(7).attributes());
        assertEquals(2.5F * GolemRank.TITAN_SCALE, GolemRank.of(6).scale(), 1.0E-5F);
        assertEquals(1920.0F, GolemRank.of(6).health());
        assertEquals(3840.0F, GolemRank.of(7).health());
        for (int r = GolemRank.MIN; r <= GolemRank.MAX; r++) {
            GolemRank rank = GolemRank.of(r);
            assertTrue(rank.vitality() <= GolemRank.HEALTH_CAP, "rank " + r + " asks for more health than vanilla allows");
            assertEquals(rank.health(), rank.vitality() * rank.fortitude(), 1.0E-3F);
        }
        assertEquals(1.0F, GolemRank.of(GolemRank.COMMON_MAX).fortitude());
    }

    @Test
    void everyAttributeHasASignature() {
        assertTrue(GolemSignature.complete());
    }

    @Test
    void aLineMarchesFromTheGolemToItsTargetInOrder() {
        GolemSignature line = new GolemSignature(GolemSignature.Shape.LINE, 6, 3, 0.0F, 0.5F);
        List<GolemSignature.Strike> strikes = line.pattern(new double[] {0, 64, 0}, new double[] {0, 64, 20}, 1.0F, 1L);
        assertEquals(6, strikes.size());
        for (int i = 1; i < strikes.size(); i++) {
            assertTrue(strikes.get(i).z() > strikes.get(i - 1).z(), "a line walks toward its target");
            assertTrue(strikes.get(i).delay() > strikes.get(i - 1).delay(), "and later the further it goes");
        }
        assertTrue(strikes.get(0).z() > 1.0D, "it starts clear of the golem's own body");
        assertTrue(strikes.get(strikes.size() - 1).z() >= 20.0D, "and ends on or past the target");
    }

    @Test
    void aRainFallsOnItsTargetAndARingRoundsTheGolem() {
        double[] golem = {0, 64, 0};
        double[] target = {30, 64, 0};
        for (MagicAttribute attribute : MagicAttribute.values()) {
            GolemSignature signature = GolemSignature.of(attribute);
            List<GolemSignature.Strike> strikes = signature.pattern(golem, target, 1.0F, 9L);
            assertEquals(signature.count(), strikes.size(), attribute + " lays the wrong number of strikes");
            for (GolemSignature.Strike strike : strikes) {
                assertTrue(strike.delay() >= 0 && strike.delay() <= signature.length(), attribute + " strikes outside its own length");
                double fromTarget = Math.hypot(strike.x() - target[0], strike.z() - target[2]);
                double fromGolem = Math.hypot(strike.x() - golem[0], strike.z() - golem[2]);
                switch (signature.shape()) {
                    case RAIN, SCATTER -> assertTrue(fromTarget <= signature.spread() + 1.0E-6D, attribute + " rains off its target");
                    case NOVA -> assertEquals(0.0D, fromTarget, 1.0E-9D);
                    case RING -> assertTrue(fromGolem <= 1.0D + signature.spread() + 1.0E-6D && fromGolem > 1.0D, attribute + " rings off its golem");
                    case MAW -> assertTrue(fromGolem < 3.0D, attribute + " bites away from its own feet");
                    case LINE -> assertTrue(fromTarget <= 30.0D, attribute + " walks off its line");
                }
            }
            assertEquals(strikes, signature.pattern(golem, target, 1.0F, 9L), attribute + " is not the same for the same seed");
        }
    }

    @Test
    void aTitansStoneIsItsHardestAndItsResistanceTheMeanOfItsAttributes() {
        List<MagicAttribute> fireDark = List.of(MagicAttribute.FIRE, MagicAttribute.DARK);
        float water = GolemResistance.factor(fireDark, MagicAttribute.WATER);
        assertEquals((GolemResistance.WEAK + 1.0F) / 2.0F, water, 1.0E-6F);
        float divine = GolemResistance.factor(fireDark, MagicAttribute.DIVINE);
        assertEquals((1.0F + GolemResistance.WEAK) / 2.0F, divine, 1.0E-6F);
        List<MagicAttribute> stone = List.of(MagicAttribute.BLOOD, MagicAttribute.PRIMORDIAL);
        assertEquals(GolemNature.of(MagicAttribute.PRIMORDIAL).physical(), GolemResistance.factor(stone, null));
        GolemNature both = GolemNature.combined(List.of(MagicAttribute.FIRE, MagicAttribute.SWORD, MagicAttribute.BLOOD));
        assertTrue(both.fireproof() && both.sweeps() && both.lifesteal() > 0.0F, "a titan has every trait of its attributes");
    }

    @Test
    void windBlowsAwayWhatHangsInTheAirAndASpatialFoldHoldsNoWind() {
        assertTrue(MagicAttribute.WIND.counters(MagicAttribute.BLOOD) && MagicAttribute.WIND.counters(MagicAttribute.ELDRITCH));
        assertTrue(MagicAttribute.SPATIAL.counters(MagicAttribute.WIND));
        assertEquals(GolemResistance.WEAK, GolemResistance.factor(MagicAttribute.WIND, MagicAttribute.SPATIAL));
        assertEquals(GolemResistance.RESISTED, GolemResistance.factor(MagicAttribute.WIND, MagicAttribute.BLOOD));
        GolemNature wind = GolemNature.of(MagicAttribute.WIND);
        assertTrue(wind.deflects() && wind.volley() > 1, "a wind golem turns arrows aside and throws a fan of gusts");
        assertTrue(GolemNature.combined(List.of(MagicAttribute.PRIMORDIAL, MagicAttribute.WIND)).deflects());
    }
}
