package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChargeTest {
    /** Three slots of level II behind a switch. */
    private final Circuit circuit = Circuit.compile(Preset.BANKED_EDGE.drawing().design());
    private final Part battery = circuit.parts().stream().filter(Part::holdsSlots).findFirst().orElseThrow();

    @Test
    void aBatteryFillsASlotAtATime() {
        Charge charge = Charge.EMPTY;
        assertEquals(0, charge.full(battery));
        assertEquals(50, charge.wants(battery));
        charge = charge.poured(battery, 30);
        assertEquals(0, charge.full(battery));
        assertEquals(20, charge.wants(battery), "half filled is kept");
        assertEquals(0.6F, charge.filling(battery), 1.0E-6F);
        charge = charge.poured(battery, 20);
        assertEquals(1, charge.full(battery));
        assertEquals(50, charge.wants(battery));
    }

    @Test
    void itHoldsNoMoreThanItsSlots() {
        Charge charge = Charge.EMPTY.poured(battery, 10_000);
        assertEquals(3, charge.full(battery));
        assertEquals(150, charge.mana(battery));
        assertEquals(0, charge.wants(battery));
        assertNull(charge.thirsty(circuit));
        assertEquals(charge, Charge.EMPTY.filled(circuit));
    }

    @Test
    void spendingTakesOneSlotAndLeavesWhatWasBeingFilled() {
        Charge charge = Charge.EMPTY.poured(battery, 70).spent(battery);
        assertEquals(20, charge.mana(battery));
        assertEquals(0, charge.spent(battery).mana(battery), "it never owes");
    }

    @Test
    void aBurstTakesEverythingAndScorchesOneCell() {
        Charge charge = Charge.EMPTY.filled(circuit).switched(true).burst(15);
        assertEquals(0, charge.mana(battery));
        assertTrue(charge.switched());
        assertEquals(Set.of(15), charge.scorched());
    }

    @Test
    void theTableMendsItAndPutsThePinBack() {
        Charge charge = new Charge(Map.of(battery.first(), 60, 99, 40), true, true, Set.of(15)).mended(circuit);
        assertEquals(60, charge.mana(battery));
        assertEquals(Map.of(battery.first(), 60), charge.mana(), "what is no battery any more is gone");
        assertTrue(charge.switched());
        assertFalse(charge.pulled());
        assertTrue(charge.scorched().isEmpty());
    }

    @Test
    void whatIsReadIsRepaired() {
        Charge charge = new Charge(Map.of(-1, 5, 400, 5, 3, -7, 4, Integer.MAX_VALUE), false, false, Set.of(-4, 900, 7));
        assertEquals(Set.of(4), charge.mana().keySet());
        assertEquals(Set.of(7), charge.scorched());
        assertTrue(new Charge(Map.of(), false, false, Set.of()).isEmpty());
        assertSame(Charge.EMPTY, Charge.EMPTY.spent(battery));
    }
}
