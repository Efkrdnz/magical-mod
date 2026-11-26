package com.efkrdnz.magical.tower.site;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TowerBlueprintTurnTest {
    @Test
    void anUnturnedBlueprintReadsItsOwnCell() {
        assertEquals(3, TowerBlueprint.turn(3, 10, false));
    }

    @Test
    void aTurnedBlueprintReadsTheCellAcrossItsMiddle() {
        assertEquals(6, TowerBlueprint.turn(3, 10, true));
        assertEquals(9, TowerBlueprint.turn(0, 10, true));
        assertEquals(0, TowerBlueprint.turn(9, 10, true));
    }
}
