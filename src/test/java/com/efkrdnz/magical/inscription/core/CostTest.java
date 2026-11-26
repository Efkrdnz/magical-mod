package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CostTest {
    private static final Design BANKED = Preset.BANKED_EDGE.drawing().design();

    private static int cut(Design design) {
        int cells = 0;
        for (int cell = 0; cell < design.plate().cells(); cell++) {
            cells += design.at(cell) == null ? 0 : 1;
        }
        return cells;
    }

    @Test
    void aFirstCutTakesDustAStoneACasterAndACrystalASlot() {
        Cost cost = Cost.recut(null, false, BANKED);
        assertEquals((cut(BANKED) + Cost.CELLS_A_DUST - 1) / Cost.CELLS_A_DUST, cost.dust());
        assertEquals(1, cost.stones());
        assertEquals(3, cost.crystals(2));
        assertEquals(0, cost.crystals(1));
    }

    @Test
    void cuttingThePaidForAgainCostsNothing() {
        assertTrue(Cost.recut(BANKED, true, BANKED).isFree());
    }

    @Test
    void whatWasNotPaidForIsCutAfresh() {
        assertEquals(Cost.recut(null, false, BANKED), Cost.recut(BANKED, false, BANKED));
    }

    @Test
    void scrapingGivesBackWhatWasPaid() {
        Cost cost = Cost.recut(BANKED, true, Design.empty(BANKED.plate()));
        assertEquals(-1, cost.stones());
        assertEquals(-3, cost.crystals(2));
        assertEquals(0, cost.dust());
        assertTrue(cost.isFree());
    }

    @Test
    void oneCellChangedIsOneDust() {
        int at = -1;
        for (int cell = 0; cell < BANKED.plate().cells() && at < 0; cell++) {
            at = BANKED.at(cell) == null && BANKED.plate().has(cell % BANKED.plate().width(), cell / BANKED.plate().width()) ? cell : -1;
        }
        Design more = BANKED.put(at, Mark.letter('A'));
        Cost cost = Cost.recut(BANKED, true, more);
        assertEquals(1, cost.dust());
        assertEquals(0, cost.stones());
    }
}
