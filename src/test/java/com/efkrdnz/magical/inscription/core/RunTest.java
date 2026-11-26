package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RunTest {
    private static final int SWITCH = Trigger.SWITCH.bit();

    private final Circuit circuit = Circuit.compile(Preset.BANKED_EDGE.drawing().design());
    private final Part battery = circuit.parts().stream().filter(Part::holdsSlots).findFirst().orElseThrow();
    private final List<StepEvent> seen = new ArrayList<>();
    private Charge charge = Charge.EMPTY.filled(circuit);

    private void steps(Run run, int count, int triggers, boolean mute) {
        for (int i = 0; i < count; i++) {
            Run.Outcome outcome = run.step(charge, triggers, part -> mute);
            charge = outcome.charge();
            seen.addAll(outcome.events());
        }
    }

    private long count(StepEvent.Type type) {
        return seen.stream().filter(event -> event.type() == type).count();
    }

    @Test
    void aSlotIsSpentWhenItArrivesAndNotWhenItLeaves() {
        Run run = new Run(circuit);
        steps(run, 1, SWITCH, false);
        assertEquals(1, count(StepEvent.Type.LEFT));
        assertEquals(150, charge.mana(battery), "on its way it is still the item's");
        int way = run.state().moving().get(0).way().steps();
        steps(run, way, SWITCH, false);
        assertEquals(1, count(StepEvent.Type.CAST));
        assertEquals(100, charge.mana(battery));
    }

    @Test
    void puttingItAwayOnTheWayLosesNothing() {
        Run run = new Run(circuit);
        steps(run, 1, SWITCH, false);
        assertTrue(run.still());
        steps(new Run(circuit), 20, 0, false);
        assertEquals(3, charge.full(battery));
    }

    @Test
    void whatIsOnItsWayCannotLeaveAgain() {
        charge = Charge.EMPTY.poured(battery, 50);
        steps(new Run(circuit), 200, SWITCH, false);
        assertEquals(1, count(StepEvent.Type.LEFT));
        assertEquals(1, count(StepEvent.Type.CAST));
        assertEquals(0, charge.mana(battery));
    }

    @Test
    void aMuteCasterKeepsItsSlot() {
        Run run = new Run(circuit);
        steps(run, 100, SWITCH, true);
        assertEquals(0, count(StepEvent.Type.LEFT));
        steps(run, 2, SWITCH, false);
        assertEquals(1, count(StepEvent.Type.LEFT), "it leaves as soon as it may");
    }

    @Test
    void whetherACasterIsMuteIsAskedOnceAStep() {
        Run run = new Run(circuit);
        int[] asked = {0};
        for (int i = 0; i < 20; i++) {
            asked[0] = 0;
            run.step(charge, SWITCH, part -> asked[0]++ >= 0);
            assertTrue(asked[0] <= 1, "asked " + asked[0] + " times");
        }
    }

    @Test
    void aPourIsSeenAtTheNextStepEvenByAStillCircuit() {
        charge = Charge.EMPTY;
        Run run = new Run(circuit);
        steps(run, 50, SWITCH, false);
        assertFalse(run.step(charge, SWITCH, part -> false).changed());
        charge = charge.poured(battery, 50);
        steps(run, 1, SWITCH, false);
        assertEquals(1, count(StepEvent.Type.LEFT));
    }

    @Test
    void aStillCircuitIsNotSteppedAndWakesForItsContact() {
        Run run = new Run(circuit);
        steps(run, 20, 0, false);
        CircuitState before = run.state();
        steps(run, 20, 0, false);
        assertTrue(before == run.state(), "it was stepped though nothing changed");
        steps(run, 1, Trigger.SNEAK.bit(), false);
        assertTrue(before == run.state(), "a contact it has not got woke it");
        steps(run, 1, SWITCH, false);
        assertEquals(1, count(StepEvent.Type.LEFT));
    }

    @Test
    void aBurstEmptiesTheItemAndScorchesWhereItHappened() {
        Design design = Design.empty(PlateKind.BLADE);
        int row = 2;
        design = design.put(PlateKind.BLADE.cell(0, row), Mark.of(MarkKind.END, Facing.EAST, 0));
        design = design.put(PlateKind.BLADE.cell(1, row), Mark.of(MarkKind.CAPACITOR, Facing.EAST, 3));
        design = design.put(PlateKind.BLADE.cell(2, row), Mark.of(MarkKind.CAPACITOR, Facing.EAST, 3));
        design = design.put(PlateKind.BLADE.cell(3, row), Mark.caster(1, Spell.verses("magical:needle"), Facing.EAST));
        design = design.put(PlateKind.BLADE.cell(4, row), Mark.of(MarkKind.END, Facing.EAST, 0));
        Circuit wrong = Circuit.compile(design);
        charge = Charge.EMPTY.filled(wrong);
        steps(new Run(wrong), 20, 0, false);
        assertEquals(1, count(StepEvent.Type.BURST));
        assertTrue(charge.mana().isEmpty());
        assertEquals(Set.of(PlateKind.BLADE.cell(3, row)), charge.scorched());
        Run after = new Run(Circuit.compile(design.without(charge.scorched())));
        charge = new Charge(Charge.EMPTY.filled(after.circuit()).mana(), false, false, charge.scorched());
        steps(after, 40, 0, false);
        assertEquals(1, count(StepEvent.Type.BURST), "a scorched caster takes nothing");
    }
}
