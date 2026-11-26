package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SlotLevelsTest {
    @Test
    void aHigherSlotAlwaysCostsMore() {
        for (int level = 1; level <= SlotLevels.MAX; level++) {
            assertTrue(SlotLevels.mana(level) > SlotLevels.mana(level - 1));
        }
    }

    @Test
    void thePurseThatCovers() {
        assertEquals(0, SlotLevels.forMana(0));
        assertEquals(0, SlotLevels.forMana(8));
        assertEquals(1, SlotLevels.forMana(9));
        assertEquals(5, SlotLevels.forMana(260));
        assertEquals(-1, SlotLevels.forMana(261));
    }

    @Test
    void aBetterMaterialNeverCarriesLess() {
        MaterialRow[] rows = {MaterialRow.PLAIN, MaterialRow.STONE, MaterialRow.IRON, MaterialRow.DIAMOND, MaterialRow.NETHERITE};
        for (int i = 1; i < rows.length; i++) {
            assertTrue(rows[i].level() >= rows[i - 1].level());
            assertTrue(rows[i].slots() >= rows[i - 1].slots());
            assertTrue(rows[i].casters() >= rows[i - 1].casters());
        }
    }
}
