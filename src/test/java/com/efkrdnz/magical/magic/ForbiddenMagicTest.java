package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.visual.SchoolMaterial;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The rules that make the underside of the pyramid a system rather than a junk drawer: one layer
 * one school, a counter that has to reach the depth it answers, and a floor nothing reaches.
 */
class ForbiddenMagicTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aForbiddenSkillIsAnsweredFromItsOwnDepthOrBelow() {
        // The depth rule is a floor, not an exact match: a counter reaching layer X answers -X and
        // everything shallower. Exact matching left tier -1 with a single legal answer in the
        // entire registry.
        MagicSkillDefinition tierOne = MagicContent.CLEANSING_RAY;
        assertEquals(0, tierOne.tier(), "this test is anchored to cleansing_ray sitting at code tier 0, shown as Tier 1");

        assertTrue(MagicCounterService.matchesForbiddenDepth(tierOne, -2), "code tier 0 reaches two layers, so it answers -2");
        assertTrue(MagicCounterService.matchesForbiddenDepth(tierOne, -1), "and anything shallower");
        assertFalse(MagicCounterService.matchesForbiddenDepth(tierOne, -3), "but never deeper");
    }

    @Test
    void aegisRefusesThePrimordialLayerAndStillAnswersEldritch() {
        assertEquals(MagicContent.PRIMORDIAL_LAYER, MagicCounterService.AEGIS_REFUSED_TIER);
        assertEquals(-5, MagicCounterService.AEGIS_REFUSED_TIER);
        // The layer waits empty, so a stand-in at -5 (not an authority id) stands for what will fill it.
        MagicSkillDefinition primordial = new MagicSkillDefinition(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("magical", "test_primordial"),
                MagicSchool.ELDRITCH, MagicSkillType.BURST, MagicContent.PRIMORDIAL_LAYER, 0,
                0.0F, 0.0F, 1.0F, 0, 0, 0, 0.0F, 0, 0);
        assertFalse(MagicCounterService.canAegisCounterIncoming(primordial), "Aegis refuses a Primordial incoming");
        assertEquals(-4, MagicContent.GRASP_OF_THE_DEEP.tier());
        assertTrue(MagicCounterService.canAegisCounterIncoming(MagicContent.GRASP_OF_THE_DEEP), "Eldritch stays answerable");
        assertTrue(MagicCounterService.canAegisCounterIncoming(MagicContent.SINGULARITY), "a -6 skill outside the authorities too");
    }

    @Test
    void theLadderKeepsTheReachEveryMovedSkillHad() {
        // The table {2, 3, 4, 4, 5} by code tier. Purification, code 1, still reaches the Sword
        // layer; the old top row, code 2, reaches Eldritch; and only Tier 5 reaches Primordial.
        assertArrayEquals(new int[] {2, 3, 4, 4, 5}, MagicCounterService.FORBIDDEN_REACH);
        assertEquals(2, MagicCounterService.forbiddenReach(0));
        assertEquals(3, MagicCounterService.forbiddenReach(1));
        assertEquals(4, MagicCounterService.forbiddenReach(2));
        assertEquals(4, MagicCounterService.forbiddenReach(3));
        assertEquals(5, MagicCounterService.forbiddenReach(4));
        for (int tier = -6; tier < 0; tier++) {
            assertEquals(0, MagicCounterService.forbiddenReach(tier), "a counter below the line reaches nothing, tier " + tier);
        }
        for (MagicSkillDefinition skill : everySkillIncludingSubSkills()) {
            // the reach == grade reading holds up to code tier 3; Tier 5 is grade 4 and reaches 5
            // The Esper line was registered after the shift at its own tier (grade == tier): it never moved.
            if (skill.tier() >= 0 && skill.tier() <= 3 && skill.grade() >= 2 && !MagicContent.isKinesis(skill.id())) {
                assertEquals(skill.grade(), MagicCounterService.forbiddenReach(skill.tier()),
                        skill.id() + " reaches a different layer than it did before the shift");
            }
        }
    }

    @Test
    void bloodIsNotLeftWithASingleAnswerInTheWholeGame() {
        // What the floor bought. Blood is the shallowest forbidden layer and the first one a player
        // meets; under exact matching, revelation was the only skill in the game that could answer
        // it, so anyone who had not unlocked that one skill had no counterplay at all.
        long answers = everySkillIncludingSubSkills().stream()
                .filter(skill -> skill.attribute().counters(MagicAttribute.BLOOD))
                .filter(skill -> MagicCounterService.matchesForbiddenDepth(skill, -1))
                .count();

        assertTrue(answers > 1, "blood has only " + answers + " answer(s) in the whole registry");
    }

    @Test
    void anOrdinaryThreatIsNotSubjectToTheDepthRuleAtAll() {
        // The rule is for forbidden magic only. Every positive-tier clash keeps working the way it
        // did before the rule existed, decided purely by attribute opposition.
        for (MagicSkillDefinition skill : everySkillIncludingSubSkills()) {
            if (skill.tier() < 0) {
                continue;
            }
            assertTrue(MagicCounterService.matchesForbiddenDepth(skill, 0), skill.id() + " vs tier 0");
            assertTrue(MagicCounterService.matchesForbiddenDepth(skill, 4), skill.id() + " vs tier 4");
        }
    }

    @Test
    void nothingInTheGameCanAnswerTheAuthorityFloor() {
        // The point of the rule: -6 needs a counter reaching six layers, the deepest reach is 5,
        // so Authority is uncounterable without a line of code saying so. If the table ever grows
        // past 5 this fails - which is the warning that the floor just became reachable.
        for (MagicSkillDefinition skill : everySkillIncludingSubSkills()) {
            assertFalse(MagicCounterService.matchesForbiddenDepth(skill, -6),
                    skill.id() + " can answer an authority skill");
        }
        assertEquals(5, java.util.Arrays.stream(MagicCounterService.FORBIDDEN_REACH).max().getAsInt(),
                "the ladder's ceiling is what makes -6 unreachable");
    }

    @Test
    void everyForbiddenLayerHasSomethingThatCanActuallyAnswerIt() {
        // A depth with no legal counter is a skill nobody can play against. This walks the real
        // registry rather than trusting a table, so it fails if a layer is left unanswerable.
        for (int layer = 1; layer <= 5; layer++) {
            final int tier = -layer;
            // The lowest code tier whose reach in the table covers this layer.
            int lowest = 0;
            while (MagicCounterService.forbiddenReach(lowest) < layer) {
                lowest++;
            }
            final int answeringTier = lowest;
            List<MagicSkillDefinition> answers = everySkillIncludingSubSkills().stream()
                    .filter(skill -> skill.tier() >= answeringTier)
                    .filter(skill -> skill.attribute().counters(MagicAttribute.BLOOD)
                            || skill.attribute().counters(MagicAttribute.DARK))
                    .toList();
            assertFalse(answers.isEmpty(), "nothing can answer tier " + tier);
            for (MagicSkillDefinition answer : answers) {
                assertTrue(MagicCounterService.matchesForbiddenDepth(answer, tier),
                        answer.id() + " should answer tier " + tier);
            }
        }
    }

    @Test
    void lightIsTheOneAnswerThatReachesEveryForbiddenSchool() {
        for (MagicAttribute forbidden : List.of(MagicAttribute.BLOOD, MagicAttribute.DARK,
                MagicAttribute.CHAOS, MagicAttribute.PRIMORDIAL, MagicAttribute.ELDRITCH)) {
            assertTrue(MagicAttribute.DIVINE.counters(forbidden), "divine must answer " + forbidden);
        }
        // And nothing answers Primordial in kind - it is the one school with no opposite.
        for (MagicAttribute attribute : MagicAttribute.values()) {
            assertFalse(MagicAttribute.PRIMORDIAL.counters(attribute),
                    "primordial must counter nothing, but claims " + attribute);
        }
    }

    @Test
    void theVoidSchoolStillBehavesExactlyAsItDidBeforeDarkExisted() {
        // Skills are still registered to school VOID. Re-pointing VOID at anything but DARK would
        // change every one of their clashes at once, which is the one thing this split must not do.
        assertEquals(MagicAttribute.DARK, MagicAttribute.fromSchool(MagicSchool.VOID));
        assertEquals(MagicAttribute.DARK, MagicAttribute.fromSchool(MagicSchool.DARK));
    }

    @Test
    void blackFlamesAndAbyssalDischargeShareTheDarkLayer() {
        for (MagicSkillDefinition skill : List.of(MagicContent.BLACK_FLAMES, MagicContent.BLACK_FLAMES_CAST,
                MagicContent.BLACK_FLAMES_IMBUE, MagicContent.BLACK_FLAMES_BRAND, MagicContent.ABYSSAL_DISCHARGE)) {
            assertEquals(-2, skill.tier(), skill.id() + " belongs on the dark layer");
            assertEquals(MagicSchool.DARK, skill.school(), skill.id() + " is dark magic, not void");
            assertEquals(MagicAttribute.DARK, skill.attribute(), skill.id() + " attribute");
        }
        // Greed's payout is not forbidden study: a sin's gift, still Void, riding the Dark row
        // by its attribute so the Primordial layer can hold the Primordial school.
        assertEquals(-2, MagicContent.VAULT_OF_AVARICE.tier());
        assertEquals(MagicSchool.VOID, MagicContent.VAULT_OF_AVARICE.school());
    }

    @Test
    void everyForbiddenSchoolHasItsOwnPaletteRatherThanTheArcaneFallback() {
        // SchoolMaterial.of falls back to ARCANE for anything it does not know, so a missing row is
        // not a crash - it is a forbidden skill quietly rendering as blue arcane magic.
        for (MagicSchool school : MagicSchool.values()) {
            if (!school.isForbidden()) {
                continue;
            }
            SchoolMaterial material = SchoolMaterial.of(school);
            assertEquals(school, material.school(), school + " fell through to " + material);
        }
    }

    @Test
    void everyForbiddenSchoolCarriesAnAttributeOfItsOwn() {
        assertEquals(MagicAttribute.BLOOD, MagicAttribute.fromSchool(MagicSchool.BLOOD));
        assertEquals(MagicAttribute.CHAOS, MagicAttribute.fromSchool(MagicSchool.CHAOS));
        assertEquals(MagicAttribute.PRIMORDIAL, MagicAttribute.fromSchool(MagicSchool.PRIMORDIAL));
        assertEquals(MagicAttribute.ELDRITCH, MagicAttribute.fromSchool(MagicSchool.ELDRITCH));
    }

    @Test
    void aMissingPlayerIsNeverHandedAFreeCast() {
        // waived() is consulted before every price in the forbidden schools. A null-safe "true"
        // here would make all of those costs free in any code path that lost its player.
        assertFalse(MagicPrice.waived(null));
    }

    /** Sub-skills count: a counter is looked up straight out of the player's unlocked set. */
    private static List<MagicSkillDefinition> everySkillIncludingSubSkills() {
        return MagicContent.orderedSkillIds().stream().map(MagicContent::get).toList();
    }
}
