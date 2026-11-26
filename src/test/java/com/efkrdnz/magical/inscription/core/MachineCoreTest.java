package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MachineCoreTest {
    @Test
    void theCoreIsAnOctagonThatRunsLoose() {
        PlateKind core = PlateKind.CORE;
        assertEquals(Carry.MACHINE, core.carry());
        assertTrue(core.loose(), "a machine runs where it stands, not in a hand");
        assertFalse(core.has(0, 0), "its corners are cut");
        assertTrue(core.has(6, 6));
        assertTrue(core.has(0, 6));
    }

    @Test
    void theMachineTriggersWorkOnMachines() {
        assertTrue(Trigger.POWERED.worksOn(Carry.MACHINE));
        assertTrue(Trigger.POWERED.worksOn(Carry.SLAB));
        assertTrue(Trigger.SIGHTED.worksOn(Carry.MACHINE));
        assertTrue(Trigger.FED.worksOn(Carry.MACHINE));
        assertFalse(Trigger.SIGHTED.worksOn(Carry.HAND));
        assertTrue(Trigger.SWITCH.worksOn(Carry.MACHINE), "a machine can still be switched on and off");
    }

    @Test
    void aCoreCarriesWhatDiamondCarries() {
        assertEquals(MaterialRow.DIAMOND.level(), MaterialRow.CORE.level());
        assertEquals(MaterialRow.DIAMOND.slots(), MaterialRow.CORE.slots());
        assertEquals(MaterialRow.DIAMOND.casters(), MaterialRow.CORE.casters());
    }
}
