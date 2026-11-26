package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where a slot goes, and when it does not. */
class RouteTest {
    private static Rig line() {
        return Rig.of(Rig.rows("o=cc=/==*=o"), 2, 0, Rig.value(2), 3, 0, Rig.value(2), 5, 0, Rig.on(Trigger.SWITCH), 8, 0, Rig.value(2));
    }

    @Test
    void capacitorsEndToEndAreOneBattery() {
        Rig rig = line();
        assertEquals(2, rig.part(2, 0).slots());
        assertEquals(rig.part(2, 0), rig.part(3, 0));
        assertEquals(2, rig.circuit.slots(0));
        assertEquals(0, rig.circuit.slots(1));
        Rig apart = Rig.of(Rig.rows("o=cc=*=o"), 2, 0, Rig.value(2), 3, 0, Rig.value(1), 5, 0, Rig.value(1));
        assertFalse(apart.part(2, 0).equals(apart.part(3, 0)), "a battery is of one level");
    }

    @Test
    void itLeavesWhenItCanAndTakesItsTime() {
        Rig rig = line().run(10);
        assertEquals(0, rig.count(StepEvent.Type.LEFT));
        rig.close(Trigger.SWITCH);
        assertEquals(1, rig.until(StepEvent.Type.LEFT, 3));
        assertTrue(rig.lit(6, 0), "the way it goes is lit");
        assertFalse(rig.live(6, 0), "but nothing is live");
        assertEquals(2, rig.until(StepEvent.Type.CAST, 5), "five cells at four a step");
        assertEquals(1, rig.state.full(rig.part(2, 0).index()));
    }

    @Test
    void oneSwingIsOneSlot() {
        Rig rig = Rig.of(Rig.rows("o=cc=/==*=o"), 2, 0, Rig.value(2), 3, 0, Rig.value(2), 5, 0, Rig.on(Trigger.SWING), 8, 0, Rig.value(2));
        rig.tap(Trigger.SWING).run(40);
        assertEquals(1, rig.count(StepEvent.Type.CAST));
        rig.tap(Trigger.SWING).run(40);
        assertEquals(2, rig.count(StepEvent.Type.CAST));
        rig.tap(Trigger.SWING).run(40);
        assertEquals(2, rig.count(StepEvent.Type.CAST), "empty");
    }

    @Test
    void nothingLeavesACircuitThatIsNotClosed() {
        Rig noStart = Rig.of(Rig.rows(" =c=*=o"), 2, 0, Rig.value(1), 4, 0, Rig.value(1)).run(20);
        assertEquals(0, noStart.count(StepEvent.Type.LEFT));
        Rig noEnd = Rig.of(Rig.rows("o=c=*= "), 2, 0, Rig.value(1), 4, 0, Rig.value(1)).run(20);
        assertEquals(0, noEnd.count(StepEvent.Type.LEFT));
        Rig closed = Rig.of(Rig.rows("o=c=*=o"), 2, 0, Rig.value(1), 4, 0, Rig.value(1)).run(20);
        assertEquals(1, closed.count(StepEvent.Type.CAST));
    }

    @Test
    void theNearestCasterThatIsReadyTakesIt() {
        Rig rig = Rig.of(Rig.rows(
                        "o=c─┬─*=o   ",
                        "    └────*=o"), 2, 0, Rig.value(1), 6, 0, Rig.value(1), 9, 1, Rig.value(1)).run(10);
        assertEquals(rig.part(6, 0).index(), rig.events.get(1).part());
        Rig busy = Rig.of(Rig.rows(
                        "o=c─┬─*=o   ",
                        "    └────*=o"), 2, 0, Rig.value(1), 6, 0, Rig.value(1), 9, 1, Rig.value(1));
        busy.state = busy.state.withRest(busy.part(6, 0).index(), 30);
        busy.run(10);
        assertEquals(busy.part(9, 1).index(), busy.events.get(1).part(), "the near one rests");
    }

    @Test
    void aCasterWithASlotOnItsWayIsNotReady() {
        Rig rig = Rig.of(Rig.rows(
                        "o=c──────┐    ",
                        "         ├─*=o",
                        "o=c──────┘    "), 2, 0, Rig.value(1), 2, 2, Rig.value(1), 11, 1, Rig.value(1));
        rig.run(1);
        assertEquals(1, rig.count(StepEvent.Type.LEFT));
        rig.run(30);
        assertEquals(2, rig.count(StepEvent.Type.CAST), "the second waits its turn");
        assertEquals(0, rig.count(StepEvent.Type.BURST));
    }

    @Test
    void atAJunctionThePreferredWayGoesFirst() {
        String[] rows = Rig.rows(
                "o=cc=+=/==*=o ",
                "     │        ",
                "     └*=o     ");
        Object[] parts = {2, 0, Rig.value(1), 3, 0, Rig.value(1), 7, 0, Rig.on(Trigger.SWITCH), 10, 0, Rig.value(1), 6, 2, Rig.value(1)};
        Rig rig = Rig.of(rows, parts).close(Trigger.SWITCH);
        rig.until(StepEvent.Type.CAST, 10);
        assertEquals(rig.part(10, 0).index(), rig.events.get(rig.events.size() - 1).part(), "though the other is nearer");
        Rig shut = Rig.of(rows, parts);
        shut.until(StepEvent.Type.CAST, 10);
        assertEquals(shut.part(6, 2).index(), shut.events.get(shut.events.size() - 1).part());
    }

    @Test
    void aSlotOnItsWayIsNotCalledBack() {
        Rig rig = Rig.of(Rig.rows("o=c=/=r=*=o"), 2, 0, Rig.value(1), 4, 0, Rig.on(Trigger.SWITCH), 6, 0, Rig.value(4), 8, 0, Rig.value(1));
        rig.close(Trigger.SWITCH).run(1).open(Trigger.SWITCH);
        assertEquals(1, rig.count(StepEvent.Type.LEFT));
        assertEquals(4 * Engine.STEPS_A_UNIT + 2, rig.until(StepEvent.Type.CAST, 60));
    }

    @Test
    void anInductorOnTheWayHoldsTheSpell() {
        Rig rig = Rig.of(Rig.rows("o=c=i=i=*=o"), 2, 0, Rig.value(1), 4, 0, Rig.value(2), 6, 0, Rig.value(1), 8, 0, Rig.value(1)).run(10);
        assertEquals(2, rig.events.get(1).turns(), "the larger counts");
    }

    @Test
    void aBatteryFeedsNoCantripGate() {
        Rig rig = Rig.of(Rig.rows("o=c=c=*=o"), 2, 0, Rig.value(1), 6, 0, Rig.value(1)).run(30);
        assertEquals(0, rig.count(StepEvent.Type.LEFT), "nothing goes through a level 0 capacitor but cantrips");
    }

    @Test
    void theBeadGoesAlongItsWay() {
        Rig rig = line().close(Trigger.SWITCH).run(1);
        Way way = rig.events.get(0).way();
        assertEquals(0.0F, way.along(0.0F), 1.0E-4F);
        assertEquals(way.cells().size(), way.along(way.steps()), 1.0E-4F);
        float before = -1.0F;
        for (float age = 0.0F; age <= way.steps(); age += 0.1F) {
            assertTrue(way.along(age) >= before);
            before = way.along(age);
        }
    }
}
