package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.entity.ascendant.AscendantTier;
import com.efkrdnz.magical.entity.ascendant.AscendantTrait;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The apex rule: the apex answers only to the apex.
 *
 * <p>It is stated once in {@link Apex} and read by the counter service, the player's ward and
 * the boss's. A rule spelled out in four places is a rule that eventually means four things, so
 * what is pinned here is the single definition and the two things that would quietly break it -
 * a skill list with nothing at the apex, and a damage path that loses which skill it came from.
 */
class ApexTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theApexBeginsAtTierFour() {
        // Code tier 3 is what the codex shows as Tier 4. The tier shift demoted the old top row
        // under it, so what is left at the apex is Judgement, Sovereign Aegis and Gabriel.
        assertEquals(3, Apex.APEX_TIER);
        assertTrue(Apex.is(MagicContent.GABRIEL_ULTIMATE_PROTECTION),
                "the player's ward has to be apex or it cannot answer an apex attack");
        assertTrue(Apex.is(MagicContent.GABRIEL_JUDGEMENT),
                "Judgement is the attack the rule was originally written for");
        assertTrue(Apex.is(MagicContent.JUDGEMENT));
        assertTrue(Apex.is(MagicContent.SOVEREIGN_AEGIS));
        assertTrue(Apex.is(MagicContent.GABRIEL));
        assertFalse(Apex.is(MagicContent.CRUCIBLE), "the old top row is below the apex now");
    }

    @Test
    void aBoostLiftsOnlyTheLadderAboveTheLine() {
        assertFalse(Apex.reaches(2, 0));
        assertTrue(Apex.reaches(3, 0));
        assertTrue(Apex.reaches(4, 0));
        assertTrue(Apex.reaches(2, 1), "the old top row, thrown by an Ascendant");
        assertFalse(Apex.reaches(1, 1), "the tier 9-10 additions stay below it");
        assertFalse(Apex.reaches(0, 1));
        assertFalse(Apex.reaches(0, -5), "a negative boost is no boost");
        assertTrue(Apex.reaches(3, -5));
        for (int tier = -6; tier < 0; tier++) {
            if (tier == MagicContent.PRIMORDIAL_LAYER) {
                continue;
            }
            assertFalse(Apex.reaches(tier, 0), "tier " + tier);
            assertFalse(Apex.reaches(tier, 10), "forbidden and Authority magic is never boosted into the apex, tier " + tier);
        }
        // the Primordial layer is apex by itself, boost or none; the layer above it is not, ever
        assertTrue(Apex.reaches(MagicContent.PRIMORDIAL_LAYER, 0));
        assertTrue(Apex.reaches(MagicContent.PRIMORDIAL_LAYER, -5));
        assertFalse(Apex.reaches(-4, 0));
        assertFalse(Apex.reaches(-4, 10));
        assertFalse(Apex.reaches(-1, 10));
        assertEquals(0, Apex.boostOf(null));
    }

    @Test
    void nothingBelowTheApexCounts() {
        assertFalse(Apex.is((MagicSkillDefinition) null));
        assertFalse(Apex.is((ResourceLocation) null));
        assertFalse(Apex.is(ResourceLocation.fromNamespaceAndPath("magical", "no_such_skill")));
        for (MagicSkillDefinition skill : MagicContent.allSkills()) {
            assertEquals(skill.tier() >= Apex.APEX_TIER || skill.tier() == MagicContent.PRIMORDIAL_LAYER,
                    Apex.is(skill), skill.id().toString());
        }
    }

    @Test
    void theAscendantAlwaysHoldsSomethingThatPierces() {
        // The boss's whole answer to a raised Ultimate Protection is an apex spell. Its base roster
        // is granted at tier 6 and never taken away, so if none of these is apex in its hands the
        // fight against a warded player is unwinnable for it at every tier. They are apex only in
        // its hands: the tier shift put them below the apex, and its cast boost puts them back.
        for (MagicSkillDefinition skill : List.of(MagicContent.CRUCIBLE, MagicContent.LEVIATHAN_COIL,
                MagicContent.HEAVENS_GAZE, MagicContent.DIASPORA, MagicContent.FALLEN_FIRMAMENT)) {
            assertTrue(Apex.reaches(skill.tier(), AscendantTier.CAST_BOOST), skill.id() + " thrown by an Ascendant");
            assertFalse(Apex.is(skill), skill.id() + " thrown by a player, or a clone, which gets no boost");
        }
    }

    @Test
    void damageCarriesTheSkillThatDealtIt() {
        // The hole this closes: SkillTargets builds indirectMagic(owner, owner), so both entities on
        // the DamageSource are the caster and the spell's identity is gone. Without the attribution
        // no spell would pierce any ward, which turns every ward in the game into an off switch.
        DamageSource anonymous = new DamageSource(Holder.direct(
                new DamageType("magical", DamageScaling.NEVER, 0.0F)));
        assertNull(Apex.skillOf(null));
        assertFalse(Apex.piercesProtection(anonymous),
                "damage nobody has claimed is not apex damage");

        ResourceLocation outer = Apex.beginAttribution(MagicContent.JUDGEMENT.id());
        try {
            assertEquals(MagicContent.JUDGEMENT.id(), Apex.skillOf(anonymous));
            assertTrue(Apex.piercesProtection(anonymous));
        } finally {
            Apex.endAttribution(outer);
        }
        assertFalse(Apex.piercesProtection(anonymous),
                "and the claim must not outlive the hurt call that made it");

        ResourceLocation demoted = Apex.beginAttribution(MagicContent.CRUCIBLE.id());
        try {
            assertFalse(Apex.piercesProtection(anonymous),
                    "Crucible was the apex before the shift; attributed and thrown by nobody in particular it no longer is");
        } finally {
            Apex.endAttribution(demoted);
        }

        MagicSkillDefinition ordinary = MagicContent.allSkills().stream()
                .filter(skill -> skill.tier() >= 0 && skill.tier() < Apex.APEX_TIER)
                .findFirst()
                .orElseThrow();
        ResourceLocation lesser = Apex.beginAttribution(ordinary.id());
        try {
            assertFalse(Apex.piercesProtection(anonymous),
                    ordinary.id() + " is below the apex and must not open a ward");
        } finally {
            Apex.endAttribution(lesser);
        }
    }

    @Test
    void attributionNestsWithoutLosingTheOuterSkill() {
        // A spell's damage can set off another spell's damage inside the same hurt call. Restoring
        // rather than clearing is what keeps the first one attributed when the second finishes.
        ResourceLocation first = Apex.beginAttribution(MagicContent.CRUCIBLE.id());
        ResourceLocation second = Apex.beginAttribution(MagicContent.HEAVENS_GAZE.id());
        Apex.endAttribution(second);
        assertEquals(MagicContent.CRUCIBLE.id(), second, "the outer skill has to come back out of begin");
        Apex.endAttribution(first);
        assertNull(first, "and nothing must be left attributed once the outermost call unwinds");
    }

    @Test
    void aWardedBoardFlipsExactlyOnceAndOnlyUpwards() {
        MobCombatSense calm = MobCombatSense.BLIND;
        MobCombatSense warded = new MobCombatSense(true, false, false);
        assertTrue(warded.demandsAnswer(calm), "the player just raised it - the wind-up is now wrong");
        assertFalse(warded.demandsAnswer(warded), "still up is not news; reacting every tick is a stutter");
        assertFalse(calm.demandsAnswer(warded), "it dropped - nothing to abandon a cast for");
        assertTrue(new MobCombatSense(false, true, false).demandsAnswer(calm),
                "an apex spell in the air is the other thing worth answering immediately");
    }

    @Test
    void onlyTheTopTwoTiersCarryAWardOfTheirOwn() {
        // The symmetric half of the rule. Handing it lower would make the mid tiers unkillable for a
        // player who has not reached an apex skill yet, and there is no apex defence for a mob to cast.
        assertFalse(AscendantTier.ECHO.has(AscendantTrait.WARD));
        assertFalse(AscendantTier.SIN_EATER.has(AscendantTrait.WARD));
        assertFalse(AscendantTier.FALLEN.has(AscendantTrait.WARD));
        assertTrue(AscendantTier.BLACK_FLAME.has(AscendantTrait.WARD));
        assertTrue(AscendantTier.AUTHORITY.has(AscendantTrait.WARD));
    }
}
