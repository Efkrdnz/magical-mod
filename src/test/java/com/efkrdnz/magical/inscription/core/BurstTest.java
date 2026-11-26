package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What goes wrong, and that nothing else does. */
class BurstTest {
    private static Rig into(int slot, int caster) {
        return Rig.of(Rig.rows("o=c=*=o"), 2, 0, Rig.value(slot), 4, 0, Rig.value(caster)).run(20);
    }

    @Test
    void levelsMustMatch() {
        for (int slot = 1; slot <= 5; slot++) {
            for (int caster = 1; caster <= 5; caster++) {
                Rig rig = into(slot, caster);
                assertEquals(slot == caster ? 1 : 0, rig.count(StepEvent.Type.CAST), slot + " into " + caster);
                assertEquals(slot < caster ? 1 : 0, rig.count(StepEvent.Type.FIZZLE), slot + " into " + caster);
                assertEquals(slot > caster ? 1 : 0, rig.count(StepEvent.Type.BURST), slot + " into " + caster);
            }
        }
    }

    @Test
    void aSlotIntoACantripCasterBursts() {
        assertEquals(1, into(1, 0).count(StepEvent.Type.BURST));
    }

    @Test
    void anExhaustIsForCantrips() {
        Rig rig = Rig.of(Rig.rows("o=c=<"), 2, 0, Rig.value(2)).run(20);
        assertEquals(1, rig.count(StepEvent.Type.BURST));
        assertEquals(2, rig.events.get(rig.events.size() - 1).level());
    }

    @Test
    void anExhaustIsTakenOnlyWhenThereIsNoCaster() {
        Rig rig = Rig.of(Rig.rows(
                "o=c─┬<      ",
                "    └────*=o"), 2, 0, Rig.value(1), 9, 1, Rig.value(1)).run(20);
        assertEquals(0, rig.count(StepEvent.Type.BURST));
        assertEquals(1, rig.count(StepEvent.Type.CAST));
    }

    @Test
    void aBurstEmptiesEverything() {
        Rig rig = Rig.of(Rig.rows(
                "o=cc=*=o      ",
                "",
                "o=cccc=/=*=o  "), 2, 0, Rig.value(3), 3, 0, Rig.value(3), 5, 0, Rig.value(1),
                2, 2, Rig.value(1), 3, 2, Rig.value(1), 4, 2, Rig.value(1), 5, 2, Rig.value(1), 7, 2, Rig.on(Trigger.SWITCH), 9, 2, Rig.value(1));
        assertEquals(4, rig.state.full(rig.part(2, 2).index()));
        rig.until(StepEvent.Type.BURST, 10);
        assertEquals(0, rig.state.full(rig.part(2, 0).index()));
        assertEquals(0, rig.state.full(rig.part(2, 2).index()));
        assertTrue(rig.state.moving().isEmpty());
    }

    @Test
    void pooledChargeIsNoBurst() {
        Rig rig = Rig.of(Rig.rows(">===o")).run(200);
        assertTrue(rig.events.isEmpty());
        assertTrue(rig.live(2, 0));
    }
}
