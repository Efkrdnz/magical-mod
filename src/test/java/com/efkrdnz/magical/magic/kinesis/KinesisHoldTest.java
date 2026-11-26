package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KinesisHoldTest {

    @Test
    void eachRungHasTheHoldsItIsPromised() {
        assertEquals(List.of(KinesisHold.CAST, KinesisHold.WRING), KinesisHold.known(HandBonds.of(0)));
        assertEquals(List.of(KinesisHold.CAST, KinesisHold.WRING, KinesisHold.CRUSH, KinesisHold.DRAIN), KinesisHold.known(HandBonds.of(1)));
        List<KinesisHold> five = List.of(KinesisHold.CAST, KinesisHold.WRING, KinesisHold.CRUSH, KinesisHold.DRAIN, KinesisHold.RAM);
        assertEquals(five, KinesisHold.known(HandBonds.of(2)));
        assertEquals(five, KinesisHold.known(HandBonds.of(4)));
    }

    @Test
    void theHoldOfAnAuthorityIsThereOnlyWithItAndTheLastRung() {
        assertTrue(KinesisHold.known(HandBonds.of(4, HandBond.SPACE)).contains(KinesisHold.REND));
        assertFalse(KinesisHold.known(HandBonds.of(3, HandBond.SPACE)).contains(KinesisHold.REND));
        assertEquals(KinesisHold.REND, KinesisHold.pick("REND", HandBonds.of(4, HandBond.SPACE)));
        assertEquals(KinesisHold.CRUSH, KinesisHold.pick("REND", HandBonds.of(4)), "it outlived the Authority");
        assertEquals(KinesisHold.CAST, KinesisHold.step(KinesisHold.REND, 1, HandBonds.of(4, HandBond.SPACE)));
        assertEquals(KinesisHold.CAST, KinesisHold.step(KinesisHold.RAM, 1, HandBonds.of(4)), "the wheel turned through it");
        assertEquals(KinesisHold.REAP, KinesisHold.pick("REAP", HandBonds.of(4, HandBond.SOUL)));
        assertEquals(KinesisHold.REAP, KinesisHold.step(KinesisHold.RAM, 1, HandBonds.of(4, HandBond.SOUL)), "the wheel stopped at somebody else's");
        assertFalse(KinesisHold.known(HandBonds.of(4, HandBond.SPACE)).contains(KinesisHold.REAP));
        assertEquals(KinesisHold.RESOUND, KinesisHold.pick("RESOUND", HandBonds.of(4, HandBond.SOUND)));
        assertEquals(KinesisHold.RESOUND, KinesisHold.step(KinesisHold.RAM, 1, HandBonds.of(4, HandBond.SOUND)), "the wheel stopped at somebody else's");
        assertFalse(KinesisHold.known(HandBonds.of(4, HandBond.SOUL)).contains(KinesisHold.RESOUND));
    }

    @Test
    void theHoldOfTheSwordsComesAButtonAtATime() {
        HandBonds rider = new HandBonds(1, null, 1);
        HandBonds saint = new HandBonds(2, null, 2);
        assertFalse(KinesisHold.known(new HandBonds(1, null, 0)).contains(KinesisHold.SWORDHAND), "a Summoner draws nothing");
        assertTrue(KinesisHold.known(rider).contains(KinesisHold.SWORDHAND));
        assertTrue(KinesisHold.SWORDHAND.has(false, rider));
        assertFalse(KinesisHold.SWORDHAND.has(true, rider), "a Rider pins");
        assertFalse(KinesisHold.SWORDHAND.has(true, new HandBonds(4, null, 1)), "the rung alone is not enough");
        assertTrue(KinesisHold.SWORDHAND.has(true, saint));
        assertEquals(2, KinesisHold.SWORDHAND.firstRung(true));
        assertEquals(KinesisHold.SWORDHAND, KinesisHold.pick("SWORDHAND", new HandBonds(4, HandBond.SPACE, 1)));
    }

    @Test
    void theTwoPowersThatComeLaterComeAtTierThree() {
        assertEquals(2, KinesisHold.WRING.firstRung(true));
        assertEquals(2, KinesisHold.CRUSH.firstRung(true));
        assertEquals(1, KinesisHold.CRUSH.firstRung(false));
        assertEquals(1, KinesisHold.DRAIN.firstRung(true));
        assertEquals(0, KinesisHold.CAST.firstRung(true));
    }

    @Test
    void everyPowerIsARealModeAndNoneIsSharedByTwoHolds() {
        Set<String> seen = new HashSet<>();
        for (KinesisHold hold : KinesisHold.values()) {
            for (boolean right : new boolean[] {false, true}) {
                assertTrue(hold.firstRung(right) >= 0, hold.power(right) + " is on no rung");
                assertTrue(seen.add(hold.power(right)), hold.power(right) + " twice");
            }
        }
    }

    @Test
    void theWheelTurnsBothWaysAndOnlyThroughWhatTheRungHas() {
        assertEquals(KinesisHold.WRING, KinesisHold.step(KinesisHold.CAST, 1, HandBonds.of(0)));
        assertEquals(KinesisHold.CAST, KinesisHold.step(KinesisHold.WRING, 1, HandBonds.of(0)));
        assertEquals(KinesisHold.DRAIN, KinesisHold.step(KinesisHold.CAST, -1, HandBonds.of(1)));
        assertEquals(KinesisHold.CAST, KinesisHold.step(KinesisHold.RAM, 0, HandBonds.of(0)), "a Hold the rung has lost reads as the first");
    }

    @Test
    void aSavedChoiceTheRungDoesNotHaveFallsBack() {
        assertEquals(KinesisHold.RAM, KinesisHold.pick("RAM", HandBonds.of(2)));
        assertEquals(KinesisHold.CRUSH, KinesisHold.pick("RAM", HandBonds.of(1)));
        assertEquals(KinesisHold.CAST, KinesisHold.pick("RAM", HandBonds.of(0)));
        assertEquals(KinesisHold.CRUSH, KinesisHold.pick("", HandBonds.of(3)), "a save from before the wheel keeps Clench on the left button");
        assertEquals(KinesisHold.CAST, KinesisHold.pick("nonsense", HandBonds.of(0)));
    }

    @Test
    void aPowerSaysWhatItNeedsInTheHand() {
        assertTrue(KinesisHold.CAST.worksOn(false, 0, true));
        assertFalse(KinesisHold.DRAIN.worksOn(false, 0, true), "ground has no life");
        assertTrue(KinesisHold.DRAIN.worksOn(true, 1, false));
        assertFalse(KinesisHold.RAM.worksOn(false, 1, false), "one body has nothing to meet");
        assertTrue(KinesisHold.RAM.worksOn(false, 1, true));
        assertTrue(KinesisHold.RAM.worksOn(false, 2, false));
        assertFalse(KinesisHold.RAM.worksOn(false, 0, true));
        assertTrue(KinesisHold.RAM.worksOn(true, 1, false));
    }

    @Test
    void anOrdinalOffTheWireIsChecked() {
        assertNull(KinesisHold.byOrdinal(-1));
        assertNull(KinesisHold.byOrdinal(99));
        assertEquals(KinesisHold.DRAIN, KinesisHold.byOrdinal(KinesisHold.DRAIN.ordinal()));
    }
}
