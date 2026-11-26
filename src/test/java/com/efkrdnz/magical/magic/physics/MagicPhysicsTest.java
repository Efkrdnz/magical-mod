package com.efkrdnz.magical.magic.physics;

import static com.efkrdnz.magical.magic.physics.SpellNature.*;
import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.MagicSchool;
import com.efkrdnz.magical.magic.SpaceRuleOperation;
import com.efkrdnz.magical.magic.SpaceTargetGroup;
import java.util.List;
import org.junit.jupiter.api.Test;

class MagicPhysicsTest {
    private static MagicPhysics.Verdict judge(String path, MagicSchool school, SpaceRuleOperation... laws) {
        return MagicPhysics.judge(SpellNatures.of(path, school), List.of(laws));
    }

    @Test
    void fireGoesOutInAVacuumAndLightDoesNot() {
        MagicPhysics.Verdict wildfire = judge("wildfire", MagicSchool.FIRE, SpaceRuleOperation.VACUUM);
        assertTrue(wildfire.fizzle(), "no oxygen, no fire");
        assertEquals(0.0D, wildfire.damage(), 1.0E-9);
        MagicPhysics.Verdict ray = judge("cleansing_ray", MagicSchool.LIGHT, SpaceRuleOperation.VACUUM);
        assertTrue(ray.untouched(), "light crosses a vacuum: " + ray);
        MagicPhysics.Verdict sun = judge("fallen_sun", MagicSchool.FIRE, SpaceRuleOperation.VACUUM);
        assertFalse(sun.fizzle(), "plasma carries its own fire");
        assertEquals(1.0D, sun.damage(), 1.0E-9);
    }

    @Test
    void windAndSoundDieInAVacuum() {
        assertTrue(judge("cyclone", MagicSchool.WATER, SpaceRuleOperation.VACUUM).fizzle(), "wind");
        assertTrue(judge("war_horn", MagicSchool.LIGHT, SpaceRuleOperation.VACUUM).fizzle(), "a horn");
        assertTrue(judge("riff", MagicSchool.ARCANE, SpaceRuleOperation.VACUUM).fizzle(), "a riff");
        assertTrue(judge("cyclone", MagicSchool.WATER, SpaceRuleOperation.DRAG_LOCK).fizzle(), "air that will not move");
    }

    @Test
    void dawnIsNullifiedByAVacuumAndTheBlackSunIsNot() {
        int dawn = SpellNatures.of("dawn", MagicSchool.PRIMORDIAL, "noon");
        MagicPhysics.Verdict heat = MagicPhysics.judge(dawn, List.of(SpaceRuleOperation.VACUUM));
        assertEquals(0.0D, heat.damage(), 1.0E-9, "no air, no heat transfer");
        assertFalse(heat.fizzle(), "the sun is still in the sky; only its heat is cut off");
        int black = SpellNatures.of("dawn", MagicSchool.PRIMORDIAL, "black_sun");
        assertTrue(MagicPhysics.judge(black, List.of(SpaceRuleOperation.VACUUM)).untouched(), "the Black Sun is not temperature");
    }

    @Test
    void theBlackFlamesKeepBurningUnderEveryLaw() {
        for (SpaceRuleOperation law : SpaceRuleOperation.values()) {
            assertTrue(judge("black_flames", MagicSchool.DARK, law).untouched(), law.name());
            assertTrue(judge("black_flames_brand", MagicSchool.DARK, law).untouched(), law.name());
        }
    }

    @Test
    void aMixedSpellKeepsTheShareOfItThatSurvives() {
        MagicPhysics.Verdict geyser = judge("scalding_geyser", MagicSchool.WATER, SpaceRuleOperation.VACUUM);
        assertEquals(0.25D, geyser.damage(), 1.0E-9, "half its water, none of its heat, averaged");
        assertFalse(geyser.fizzle());
        MagicPhysics.Verdict anvil = judge("anvil_fall", MagicSchool.FIRE, SpaceRuleOperation.REMOVE_GRAVITY);
        assertEquals(2.0D / 3.0D, anvil.damage(), 1.0E-9, "an anvil with no gravity still has mass and heat");
    }

    @Test
    void lawsCompoundAndPressureFeedsAFire() {
        assertEquals(1.5D, judge("smokestack", MagicSchool.FIRE, SpaceRuleOperation.CRUSH_PRESSURE).damage(), 1.0E-9);
        assertEquals(1.5D * 1.25D, judge("smokestack", MagicSchool.FIRE,
                SpaceRuleOperation.CRUSH_PRESSURE, SpaceRuleOperation.DESTABILIZE_ENTROPY).damage(), 1.0E-9);
        assertTrue(judge("wildfire", MagicSchool.FIRE, SpaceRuleOperation.CRUSH_PRESSURE, SpaceRuleOperation.VACUUM).fizzle(),
                "no pressure brings back air that is not there");
    }

    @Test
    void timeHoldsASpellRatherThanPuttingItOut() {
        MagicPhysics.Verdict frozen = judge("wildfire", MagicSchool.FIRE, SpaceRuleOperation.STASIS_TIME);
        assertTrue(frozen.frozen());
        assertFalse(frozen.fizzle(), "held, not snuffed");
        assertEquals(0.0D, frozen.damage(), 1.0E-9);
        assertTrue(judge("wildfire", MagicSchool.FIRE, SpaceRuleOperation.SLOW_TIME).slowed());
        assertTrue(judge("wildfire", MagicSchool.FIRE, SpaceRuleOperation.HASTEN_TIME).hurried());
        assertTrue(judge("loose", MagicSchool.SWORD, SpaceRuleOperation.STOP).held(), "a thrown blade stops");
        assertFalse(judge("cleansing_ray", MagicSchool.LIGHT, SpaceRuleOperation.STOP).held(), "light does not");
    }

    @Test
    void everyLawAndNatureHasAnAnswer() {
        for (SpaceRuleOperation law : SpaceRuleOperation.values()) {
            for (SpellNature nature : SpellNature.values()) {
                double f = MagicPhysics.factor(law, nature);
                assertTrue(f == MagicPhysics.SNUFF || f >= 0.0D, law + " " + nature);
                if (law.clear() || nature == MYTHIC) {
                    assertEquals(1.0D, f, 1.0E-9, "a cleared law and a myth are untouched: " + law + " " + nature);
                }
            }
        }
    }

    @Test
    void exceptUserLeavesTheWritersMagicAloneAndProjectilesDoesNot() {
        assertFalse(MagicPhysics.touchesSpell(SpaceTargetGroup.EVERYTHING_EXCEPT_USER, true), "my own fire keeps burning");
        assertTrue(MagicPhysics.touchesSpell(SpaceTargetGroup.EVERYTHING_EXCEPT_USER, false), "theirs goes out");
        assertTrue(MagicPhysics.touchesSpell(SpaceTargetGroup.EVERYTHING, true), "Everything is everything");
        assertTrue(MagicPhysics.touchesSpell(SpaceTargetGroup.PROJECTILES, true), "a spell is a projectile");
        assertFalse(MagicPhysics.touchesSpell(SpaceTargetGroup.LIVING_ENTITIES, false), "a law on bodies leaves spells in flight");
        assertTrue(MagicPhysics.touchesHit(SpaceTargetGroup.LIVING_ENTITIES, true, false), "but insulates the bodies they land on");
        assertTrue(MagicPhysics.touchesHit(SpaceTargetGroup.PLAYERS, false, true));
        assertFalse(MagicPhysics.touchesHit(SpaceTargetGroup.PLAYERS, false, false));
        assertFalse(MagicPhysics.touchesBody(SpaceTargetGroup.EVERYTHING_EXCEPT_USER, true, true, true));
        assertFalse(MagicPhysics.touchesBody(SpaceTargetGroup.PROJECTILES, false, true, false));
    }

    @Test
    void theSmotheringLawsAreTheOnesThatTakeTheAir() {
        assertTrue(MagicPhysics.smothers(SpaceRuleOperation.VACUUM));
        assertTrue(MagicPhysics.smothers(SpaceRuleOperation.IMPLODE_PRESSURE));
        assertTrue(MagicPhysics.smothers(SpaceRuleOperation.STABILIZE_ENTROPY));
        assertFalse(MagicPhysics.smothers(SpaceRuleOperation.THIN_AIR));
        assertFalse(MagicPhysics.smothers(SpaceRuleOperation.STASIS_TIME));
    }

    @Test
    void theRefusalSaysWhichAirWasMissing() {
        assertEquals("message.magical.space.fizzle.smothered", SpaceMagic.refusalKey(SpellNatures.of("wildfire", MagicSchool.FIRE)));
        assertEquals("message.magical.space.fizzle.silent", SpaceMagic.refusalKey(SpellNatures.of("war_horn", MagicSchool.LIGHT)));
        assertEquals("message.magical.space.fizzle.still", SpaceMagic.refusalKey(SpellNatures.of("cyclone", MagicSchool.WATER)));
    }
}
