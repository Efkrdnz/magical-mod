package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.tower.DungeonTowerService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/**
 * Ten Thousand Years and The Last Hour are handed out by {@code /magical unlock} and
 * {@code unlockall} and by nothing else: no level-up reward, no tower offer, no Envy, no fusion.
 * Envy also stops reaching the catastrophe row, which it used to through a guard written before the
 * tier shift.
 */
class CommandOnlySkillsTest {
    private static final List<MagicSkillDefinition> COMMAND_ONLY = List.of(MagicContent.TEN_THOUSAND_YEARS, MagicContent.LAST_HOUR);

    @Test
    void theCommandsCanGrantThem() {
        for (MagicSkillDefinition skill : COMMAND_ONLY) {
            assertTrue(MagicContent.ALL_SKILLS.contains(skill.id()), skill.id() + " must be in unlockall");
            assertTrue(MagicContent.commandIds().contains(skill.id().getPath()), skill.id() + " must be offered to /magical unlock");
            assertTrue(MagicContent.isCommandOnly(skill.id()));
            assertFalse(MagicContent.isCreatedSkill(skill.id()));
            assertFalse(MagicContent.isSubSkill(skill.id()));
        }
    }

    @Test
    void noLevelUpRollsThem() {
        Set<ResourceLocation> everyOther = new HashSet<>(MagicContent.orderedSkillIds());
        for (MagicSkillDefinition skill : COMMAND_ONLY) {
            everyOther.remove(skill.id());
        }
        RandomSource random = RandomSource.create(7L);
        for (int i = 0; i < 50; i++) {
            assertNull(MagicContent.randomProficiencyReward(everyOther, random), "only the command-only skills were left");
        }
    }

    @Test
    void noTowerFloorOffersThem() {
        PlayerMagicState state = new PlayerMagicState();
        for (MagicSkillDefinition skill : COMMAND_ONLY) {
            assertFalse(DungeonTowerService.offersGeneralSkill(skill, 4, Set.of(), state), skill.id() + " must not be offered by the tower");
        }
        assertTrue(DungeonTowerService.offersGeneralSkill(MagicContent.CRUCIBLE, 4, Set.of(), state), "an ordinary skill still is");
    }

    @Test
    void envyAwakensNoCatastrophe() {
        for (MagicSkillDefinition skill : List.of(MagicContent.TEN_THOUSAND_YEARS, MagicContent.LAST_HOUR, MagicContent.EVENT_HORIZON,
                MagicContent.EQUINOX, MagicContent.CYCLONE, MagicContent.GABRIEL, MagicContent.GABRIEL_JUDGEMENT)) {
            assertFalse(MagicContent.envyMayAwaken(skill), skill.id() + " must not be awakened by Envy");
        }
        assertTrue(MagicContent.envyMayAwaken(MagicContent.ARCANE_SNAP));
        assertTrue(MagicContent.envyMayAwaken(MagicContent.JUDGEMENT), "the Tier 4 Judgement still answers to Envy");
    }

    @Test
    void noFusionMakesThem() {
        for (MagicFusionService.FusionRecipe recipe : MagicFusionService.recipes()) {
            for (MagicSkillDefinition skill : COMMAND_ONLY) {
                assertFalse(recipe.outputSkill().equals(skill.id()), recipe.key() + " must not make " + skill.id());
            }
        }
    }
}
