package com.efkrdnz.magical.magic.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class StanceModeTest {

    @Test
    void rendSeparatesWhatItOpensAndReapWhatItDoesToASoul() {
        assertEquals(List.of(StanceMode.CRACK, StanceMode.STORAGE, StanceMode.POCKET, StanceMode.GATE, StanceMode.RIFT, StanceMode.SQUEEZE),
                StanceMode.of(HandStance.REND));
        assertEquals(List.of(StanceMode.PULL, StanceMode.SPIRIT, StanceMode.SIPHON), StanceMode.of(HandStance.REAP));
        for (HandStance stance : HandStance.values()) {
            boolean modal = stance == HandStance.REND || stance == HandStance.REAP;
            assertEquals(modal, StanceMode.hasModes(stance), stance.name());
        }
    }

    @Test
    void sneakAndScrollWalksRoundTheModesOfItsOwnStanceOnly() {
        assertEquals(StanceMode.STORAGE, StanceMode.step(HandStance.REND, StanceMode.CRACK, 1));
        assertEquals(StanceMode.SQUEEZE, StanceMode.step(HandStance.REND, StanceMode.CRACK, -1));
        assertEquals(StanceMode.CRACK, StanceMode.step(HandStance.REND, StanceMode.SQUEEZE, 1));
        assertEquals(StanceMode.PULL, StanceMode.step(HandStance.REAP, StanceMode.SIPHON, 1));
        // A mode of another stance is no place to step from: it starts at the first.
        assertEquals(StanceMode.STORAGE, StanceMode.step(HandStance.REND, StanceMode.SIPHON, 1));
        assertNull(StanceMode.step(HandStance.BRAWL, null, 1));
    }

    @Test
    void aSavedModeIsKeptOnlyWhereItBelongs() {
        assertEquals(StanceMode.GATE, StanceMode.pick(HandStance.REND, "GATE"));
        assertEquals(StanceMode.CRACK, StanceMode.pick(HandStance.REND, "SIPHON"));
        assertEquals(StanceMode.PULL, StanceMode.pick(HandStance.REAP, ""));
        assertNull(StanceMode.pick(HandStance.GUARD, "GATE"));
        assertTrue(StanceMode.byOrdinal(-1) == null && StanceMode.byOrdinal(StanceMode.values().length) == null);
        assertFalse(StanceMode.hasModes(HandStance.PUPPETEER));
    }
}
