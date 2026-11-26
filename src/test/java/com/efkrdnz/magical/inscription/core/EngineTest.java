package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Every mark, on exact steps. */
class EngineTest {
    @Test
    void aSourceLightsItsNetAndLetteringCarriesIt() {
        Rig rig = Rig.of(Rig.rows(">=SAFE=o")).run(1);
        assertTrue(rig.live(1, 0));
        assertTrue(rig.live(4, 0), "a word is metal");
        assertTrue(rig.live(7, 0));
    }

    @Test
    void aSwitchPassesOnTheStepAfterItIsClosed() {
        Rig rig = Rig.of(Rig.rows(">=/=<"), 2, 0, Rig.on(Trigger.SWITCH)).run(3);
        assertFalse(rig.live(3, 0));
        rig.close(Trigger.SWITCH).run(1);
        assertTrue(rig.live(3, 0));
        rig.open(Trigger.SWITCH).run(1);
        assertFalse(rig.live(3, 0));
    }

    @Test
    void aNormallyClosedContactIsTheOtherWayRound() {
        Rig rig = Rig.of(Rig.rows(">=/=<"), 2, 0, Rig.onUnless(Trigger.PIN)).run(3);
        assertTrue(rig.live(3, 0));
        rig.close(Trigger.PIN).run(1);
        assertFalse(rig.live(3, 0));
    }

    @Test
    void aMomentaryContactHoldsFourSteps() {
        Rig rig = Rig.of(Rig.rows(">=/=<"), 2, 0, Rig.on(Trigger.SWING)).run(2);
        rig.tap(Trigger.SWING);
        for (int step = 0; step < Engine.MOMENT_STEPS; step++) {
            assertTrue(rig.live(3, 0), "step " + step);
            rig.run(1);
        }
        assertFalse(rig.live(3, 0));
    }

    @Test
    void aResistorWaitsHalfASecondForEachOfItsNumber() {
        Rig rig = Rig.of(Rig.rows(">=/=r=<"), 2, 0, Rig.on(Trigger.SWITCH), 4, 0, Rig.value(3)).run(2);
        rig.close(Trigger.SWITCH).run(1);
        assertTrue(rig.live(3, 0));
        rig.run(3 * Engine.STEPS_A_UNIT - 1);
        assertFalse(rig.live(5, 0));
        rig.run(1);
        assertTrue(rig.live(5, 0));
        rig.open(Trigger.SWITCH).run(2);
        assertFalse(rig.live(5, 0), "off at once");
    }

    @Test
    void aResistorStartsAgainWhenItIsInterrupted() {
        Rig rig = Rig.of(Rig.rows(">=/=r=<"), 2, 0, Rig.on(Trigger.SWITCH), 4, 0, Rig.value(2)).run(2);
        rig.close(Trigger.SWITCH).run(8).open(Trigger.SWITCH).run(1).close(Trigger.SWITCH).run(8);
        assertFalse(rig.live(5, 0));
        rig.run(4);
        assertTrue(rig.live(5, 0));
    }

    @Test
    void anInductorHoldsOnForTheSquareOfItsTurns() {
        for (int turns = 1; turns <= 3; turns++) {
            Rig rig = Rig.of(Rig.rows(">=/=i=<"), 2, 0, Rig.on(Trigger.SWITCH), 4, 0, Rig.value(turns)).run(2);
            rig.close(Trigger.SWITCH).run(3).open(Trigger.SWITCH).run(1);
            assertFalse(rig.live(3, 0));
            rig.run(turns * turns * Engine.STEPS_A_UNIT);
            assertTrue(rig.live(5, 0), "N " + turns);
            rig.run(1);
            assertFalse(rig.live(5, 0), "N " + turns);
        }
    }

    @Test
    void aCantripCapacitorFillsPassesAndEmpties() {
        Rig rig = Rig.of(Rig.rows(">=/=c=<"), 2, 0, Rig.on(Trigger.SWITCH)).run(2);
        rig.close(Trigger.SWITCH).run(1);
        rig.run(Engine.CAPACITOR_FULL - 1);
        assertFalse(rig.live(5, 0), "still filling");
        rig.run(1);
        assertTrue(rig.live(5, 0));
        rig.open(Trigger.SWITCH).run(1 + Engine.CAPACITOR_FULL - 1);
        assertTrue(rig.live(5, 0), "still emptying");
        rig.run(1);
        assertFalse(rig.live(5, 0));
    }

    @Test
    void whatACantripCapacitorHasNotFilledItDoesNotGiveBack() {
        Rig rig = Rig.of(Rig.rows(">=/=c=<"), 2, 0, Rig.on(Trigger.SWITCH)).run(2);
        rig.close(Trigger.SWITCH).run(Engine.CAPACITOR_FULL / 2);
        rig.open(Trigger.SWITCH);
        for (int i = 0; i < Engine.CAPACITOR_FULL; i++) {
            assertFalse(rig.run(1).live(5, 0), "half full, and " + i + " steps after");
        }
    }

    @Test
    void aGapNeedsItsControl() {
        Rig rig = Rig.of(Rig.rows(
                ">=/┐   ",
                "   │   ",
                ">==|==<"), 2, 0, Rig.on(Trigger.SWITCH)).run(4);
        assertFalse(rig.live(4, 2));
        rig.close(Trigger.SWITCH).run(3);
        assertTrue(rig.live(4, 2));
    }

    @Test
    void aGapsControlIsNotWiredToWhatItCarries() {
        Rig rig = Rig.of(Rig.rows(
                ">=/┐   ",
                "   │   ",
                ">==|==<"), 2, 0, Rig.on(Trigger.SWITCH)).run(6);
        assertFalse(rig.live(3, 1), "charge does not come back up the control");
    }

    @Test
    void aJunctionPrefersAndThenOverflows() {
        Rig rig = Rig.of(Rig.rows(
                ">=+=/=<",
                "  ┃    ".replace('┃', '│'),
                "  o    "), 4, 0, Rig.on(Trigger.SWITCH));
        rig.run(1);
        assertTrue(rig.live(1, 0));
        rig.run(1);
        assertTrue(rig.live(3, 0), "the preferred way at once");
        assertFalse(rig.live(2, 1));
        rig.run(Engine.JUNCTION_FULL);
        assertTrue(rig.live(2, 1), "full, so it goes round");
        rig.close(Trigger.SWITCH).run(1);
        assertFalse(rig.live(2, 1), "drained again");
        assertTrue(rig.live(3, 0));
    }

    @Test
    void aCantripCasterFiresAndRestsAndPassesItsPulseOn() {
        Rig rig = Rig.of(Rig.rows(">=*=o"));
        assertEquals(2, rig.until(StepEvent.Type.CAST, 5));
        assertTrue(rig.live(3, 0), "its out is live as it fires");
        assertEquals(Engine.CASTER_REST, rig.until(StepEvent.Type.CAST, 20), "no faster than ten ticks");
    }

    @Test
    void aCasterOfALevelDoesNotFeelACantrip() {
        Rig rig = Rig.of(Rig.rows(">=*=o"), 2, 0, Rig.value(1)).run(30);
        assertEquals(0, rig.count(StepEvent.Type.CAST));
        assertFalse(rig.live(3, 0));
    }

    @Test
    void anExhaustVentsOnceAsItComesOn() {
        Rig rig = Rig.of(Rig.rows(">=/=<"), 2, 0, Rig.on(Trigger.SWITCH)).close(Trigger.SWITCH).run(20);
        assertEquals(1, rig.count(StepEvent.Type.VENT));
        rig.open(Trigger.SWITCH).run(3).close(Trigger.SWITCH).run(3);
        assertEquals(2, rig.count(StepEvent.Type.VENT));
    }

    @Test
    void aLinkIsTheSameMetalWhereverItIs() {
        Rig rig = Rig.of(Rig.rows(">=@", "", "    @=o"), 2, 0, Rig.value(4), 4, 2, Rig.value(4)).run(1);
        assertTrue(rig.live(6, 2));
        Rig apart = Rig.of(Rig.rows(">=@", "", "    @=o"), 2, 0, Rig.value(4), 4, 2, Rig.value(5)).run(3);
        assertFalse(apart.live(6, 2));
    }

    @Test
    void aBatteryDoesNotPassCantrips() {
        Rig rig = Rig.of(Rig.rows(">=c=o"), 2, 0, Rig.value(1)).run(30);
        assertFalse(rig.live(3, 0));
    }

    @Test
    void theSameBeginningGivesTheSameEnd() {
        Rig one = Rig.of(Rig.rows(">=/=i=r=*=o"), 2, 0, Rig.on(Trigger.SWING)).tap(Trigger.SWING).run(60);
        Rig two = Rig.of(Rig.rows(">=/=i=r=*=o"), 2, 0, Rig.on(Trigger.SWING)).tap(Trigger.SWING).run(60);
        assertTrue(one.state.same(two.state));
        assertEquals(one.events, two.events);
    }

    @Test
    void whatIsStillStaysStill() {
        Rig rig = Rig.of(Rig.rows(">=/=<"), 2, 0, Rig.on(Trigger.SWITCH)).run(5);
        CircuitState before = rig.state;
        rig.run(1);
        assertTrue(before.same(rig.state));
    }
}
