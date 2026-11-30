package com.efkrdnz.magical.magic.golem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.MagicAttribute;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.cast.MagicCastContent;
import com.efkrdnz.magical.magic.primordial.StormElement;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A golem's book is real skills of the mod, and a titan's combinations are the mod's own fusions:
 * these hold the book to what a mob may cast, to its attributes and its rank, and the combinations to
 * the fusion table - Fire and Dark throw Black Flames, Fire and Water cast Scalding Geyser.
 */
class GolemSpellsTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        MagicCastContent.init();
    }

    @Test
    void aPoolHoldsOnlyItsAttributesCastableSkillsUpToItsRank() {
        for (MagicAttribute attribute : MagicAttribute.values()) {
            for (int rank = GolemRank.MIN; rank <= GolemRank.MAX; rank++) {
                for (MagicSkillDefinition skill : GolemSpells.pool(attribute, rank)) {
                    assertEquals(attribute, skill.attribute(), skill.id() + " is not " + attribute);
                    assertTrue(GolemSpells.castable(skill), skill.id() + " is not mob-castable");
                    assertFalse(MagicContent.isSubSkill(skill.id()) || MagicContent.CREATED_SKILLS.contains(skill.id()),
                            skill.id() + " is a fusion or a sub-skill in a common pool");
                    assertTrue(skill.tier() < 0 ? rank >= GolemSpells.LAYERS_FROM : skill.tier() <= GolemSpells.highestTier(rank),
                            skill.id() + " is beyond rank " + rank);
                }
            }
        }
    }

    @Test
    void theFiveMagicalAttributesEachHaveSomethingToCast() {
        for (MagicAttribute attribute : List.of(MagicAttribute.ARCANE, MagicAttribute.FIRE, MagicAttribute.WATER,
                MagicAttribute.SPATIAL, MagicAttribute.DIVINE, MagicAttribute.DARK)) {
            assertFalse(GolemSpells.pool(attribute, 1).isEmpty(), attribute + " has nothing for a rank 1 golem");
        }
    }

    @Test
    void fireAndDarkThrowBlackFlamesAndFusionsComeFromTheFusionTable() {
        assertTrue(GolemSpells.throwsBlackFlames(List.of(MagicAttribute.FIRE, MagicAttribute.DARK)));
        assertFalse(GolemSpells.throwsBlackFlames(List.of(MagicAttribute.FIRE, MagicAttribute.WATER)));
        assertTrue(skills(GolemSpells.combos(List.of(MagicAttribute.FIRE, MagicAttribute.WATER))).contains(MagicContent.SCALDING_GEYSER.id()));
        assertTrue(skills(GolemSpells.combos(List.of(MagicAttribute.DIVINE, MagicAttribute.WATER))).contains(MagicContent.DAWNWELL.id()));
        assertTrue(GolemSpells.combos(List.of(MagicAttribute.FIRE)).isEmpty(), "one attribute fuses with nothing");
        for (GolemSpells.Combo combo : GolemSpells.combos(List.of(MagicAttribute.values()))) {
            for (ResourceLocation id : combo.skills()) {
                assertTrue(MagicContent.get(id).tier() != 4, combo.key() + " hands a titan a Tier 5 catastrophe");
            }
        }
    }

    @Test
    void aTitanKnowsItsCombinationsAndACommonGolemDoesNot() {
        List<ResourceLocation> titan = GolemSpells.book(List.of(MagicAttribute.FIRE, MagicAttribute.WATER), GolemRank.TITAN_MIN, 7L);
        assertTrue(titan.contains(MagicContent.SCALDING_GEYSER.id()), "a Fire and Water titan must know Scalding Geyser: " + titan);
        for (MagicAttribute attribute : MagicAttribute.values()) {
            for (int rank = GolemRank.MIN; rank <= GolemRank.COMMON_MAX; rank++) {
                for (ResourceLocation id : GolemSpells.book(List.of(attribute), rank, 3L)) {
                    assertFalse(MagicContent.CREATED_SKILLS.contains(id), "a common golem knows the fusion " + id);
                }
            }
        }
    }

    @Test
    void aBookIsTheSameForTheSameSeedAndGrowsWithRank() {
        List<MagicAttribute> fire = List.of(MagicAttribute.FIRE);
        assertEquals(GolemSpells.book(fire, 3, 42L), GolemSpells.book(fire, 3, 42L));
        assertTrue(GolemSpells.book(fire, 5, 42L).size() >= GolemSpells.book(fire, 1, 42L).size());
        assertEquals(GolemSpells.perAttribute(1), GolemSpells.book(fire, 1, 42L).size());
    }

    @Test
    void primordialAndWindRaiseTheStormAndTheThirdAttributeIsWhatItIsMadeOf() {
        assertTrue(GolemSpells.raisesCyclone(List.of(MagicAttribute.PRIMORDIAL, MagicAttribute.WIND)));
        assertFalse(GolemSpells.raisesCyclone(List.of(MagicAttribute.PRIMORDIAL, MagicAttribute.WATER)), "water carries no storm");
        assertEquals(StormElement.DUST, GolemSpells.stormOf(List.of(MagicAttribute.WIND, MagicAttribute.PRIMORDIAL)));
        assertEquals(StormElement.EMBER, GolemSpells.stormOf(List.of(MagicAttribute.PRIMORDIAL, MagicAttribute.WIND, MagicAttribute.FIRE)));
        assertEquals(StormElement.TIDE, GolemSpells.stormOf(List.of(MagicAttribute.WATER, MagicAttribute.PRIMORDIAL, MagicAttribute.WIND)));
        assertEquals(StormElement.STEEL, GolemSpells.stormOf(List.of(MagicAttribute.SWORD, MagicAttribute.PRIMORDIAL, MagicAttribute.WIND)));
        assertEquals(null, GolemSpells.stormOf(List.of(MagicAttribute.PRIMORDIAL, MagicAttribute.WIND, MagicAttribute.CHAOS)));
        for (MagicAttribute attribute : MagicAttribute.values()) {
            StormElement element = GolemSpells.stormElement(attribute);
            assertEquals(attribute == MagicAttribute.CHAOS, element == null, attribute + " has no storm");
            assertEquals(attribute == MagicAttribute.WIND, element == StormElement.DUST, attribute + ": only wind makes a plain storm");
        }
        for (int turn = 0; turn < 64; turn++) {
            StormElement next = GolemSpells.chaosStorm(42L, turn);
            assertTrue(next != StormElement.DUST, "chaos turned its storm calm");
            assertEquals(next, GolemSpells.chaosStorm(42L, turn));
        }
    }

    @Test
    void theCycloneIsWind() {
        assertEquals(MagicAttribute.WIND, MagicContent.CYCLONE.attribute());
    }

    private static List<ResourceLocation> skills(List<GolemSpells.Combo> combos) {
        return combos.stream().flatMap(c -> c.skills().stream()).toList();
    }
}
