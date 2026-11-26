package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The rarity and penalty tables after the tier shift.
 *
 * <p>Two things are pinned: the exact numbers, and the promise behind them - every skill the shift
 * moved out of the old Tier 4 and Tier 5 reads at its new tier what the old formula gave it at its
 * old one, which is its grade. A demotion must not hand out buffs.
 */
class TierTablesTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void rewardWeightsKeepTheOldOdds() {
        int[] expected = {128, 6, 4, 1, 1};
        for (int tier = 0; tier <= 4; tier++) {
            assertEquals(expected[tier], TierTables.rewardWeight(tier), "tier " + tier);
        }
        assertEquals(1, TierTables.rewardWeight(9), "a tier past the table reads its last entry");
    }

    @Test
    void envyTables() {
        int[] chance = {100, 70, 35, 35, 35};
        int[] required = {160, 800, 1360, 1360, 1360};
        int[] gain = {3, 5, 6, 6, 6};
        for (int tier = 0; tier <= 4; tier++) {
            assertEquals(chance[tier], TierTables.envyChance(tier), "chance, tier " + tier);
            assertEquals(required[tier], TierTables.envyRequiredBase(tier), "required, tier " + tier);
            assertEquals(gain[tier], TierTables.envyGain(tier), "gain, tier " + tier);
        }
        for (int tier = -6; tier < 0; tier++) {
            // Forbidden and Authority magic did not move, so it reads the old tier-0 row it always read.
            assertEquals(100, TierTables.envyChance(tier));
            assertEquals(80, TierTables.envyRequiredBase(tier));
            assertEquals(2, TierTables.envyGain(tier));
        }
    }

    @Test
    void devourRanks() {
        int[] expected = {2, 4, 5, 5, 5};
        for (int tier = 0; tier <= 4; tier++) {
            assertEquals(expected[tier], TierTables.devourRank(tier), "tier " + tier);
        }
        for (int tier = -6; tier < 0; tier++) {
            assertEquals(1, TierTables.devourRank(tier), "tier " + tier);
        }
    }

    @Test
    void hitProficiency() {
        for (int tier = 0; tier <= 4; tier++) {
            assertEquals(Math.min(3, 1 + tier), TierTables.hitProficiency(tier), "tier " + tier);
        }
        for (int tier = -6; tier < 0; tier++) {
            assertEquals(1, TierTables.hitProficiency(tier), "tier " + tier);
        }
    }

    @Test
    void towerFloorsOpenTheOldRowsWhereTheyAlwaysOpened() {
        for (int floor = -2; floor <= 4; floor++) {
            assertEquals(0, TierTables.towerMaxTier(floor), "floor " + floor);
        }
        assertEquals(1, TierTables.towerMaxTier(5));
        assertEquals(1, TierTables.towerMaxTier(6));
        for (int floor = 7; floor <= 40; floor++) {
            assertEquals(4, TierTables.towerMaxTier(floor), "floor " + floor);
        }
    }

    @Test
    void everySkillMovedOutOfTheOldTopTwoRowsReadsWhatItAlwaysRead() {
        for (ResourceLocation id : MagicContent.orderedSkillIds()) {
            MagicSkillDefinition skill = MagicContent.get(id);
            int old = skill.grade();
            // The Esper line was registered after the shift at its own tier: nothing of it moved.
            if (skill.tier() < 0 || old < 3 || MagicContent.isKinesis(id)) {
                continue;
            }
            int tier = skill.tier();
            assertEquals(80 + old * old * 80, TierTables.envyRequiredBase(tier), id + " envy required");
            assertEquals(2 + old, TierTables.envyGain(tier), id + " envy gain");
            assertEquals(old == 3 ? 70 : 35, TierTables.envyChance(tier), id + " envy chance");
            assertEquals(old + 1, TierTables.devourRank(tier), id + " devour rank");
            assertEquals(1 + old / 2, TierTables.hitProficiency(tier), id + " hit proficiency");
            assertEquals(old == 3 ? 5 : 7, firstFloorOffering(tier), id + " first tower floor");
        }
    }

    private static int firstFloorOffering(int tier) {
        for (int floor = 0; floor <= 100; floor++) {
            if (TierTables.towerMaxTier(floor) >= tier) {
                return floor;
            }
        }
        return -1;
    }
}
