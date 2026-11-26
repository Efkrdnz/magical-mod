package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The folds stop at a boss arena, a dream and a pocket; every other dimension stays open. */
class SpaceWalkerSealsTest {

    @Test
    void theBossAndPrivateDimensionsAreSealedByDefault() {
        for (String sealed : List.of("magical:chronos_end", "magical:dream", "magical:pocket_space")) {
            assertTrue(SpaceWalkerSeals.isSealed(sealed, SpaceWalkerSeals.DEFAULT_SEALED), sealed);
        }
    }

    @Test
    void vanillaDungeonsAndOtherModsStayOpen() {
        for (String open : List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end",
                "magical:dungeon_tower", "magical:tower_liminal", "magical:torn_firmament", "twilightforest:twilight_forest")) {
            assertFalse(SpaceWalkerSeals.isSealed(open, SpaceWalkerSeals.DEFAULT_SEALED), open);
        }
    }

    @Test
    void anIdMatchesWholeNotByItsPath() {
        assertFalse(SpaceWalkerSeals.isSealed("othermod:dream", SpaceWalkerSeals.DEFAULT_SEALED));
        assertFalse(SpaceWalkerSeals.isSealed("magical:dream_two", SpaceWalkerSeals.DEFAULT_SEALED));
        assertTrue(SpaceWalkerSeals.isSealed(" magical:dream ", List.of("magical:dream")), "stray spaces in a config entry");
        assertFalse(SpaceWalkerSeals.isSealed("", SpaceWalkerSeals.DEFAULT_SEALED));
        assertFalse(SpaceWalkerSeals.isSealed(null, SpaceWalkerSeals.DEFAULT_SEALED));
    }

    @Test
    void aPackCanSealAnotherModsBossDimension() {
        assertTrue(SpaceWalkerSeals.isSealed("othermod:boss_arena", List.of("othermod:boss_arena")));
    }
}
