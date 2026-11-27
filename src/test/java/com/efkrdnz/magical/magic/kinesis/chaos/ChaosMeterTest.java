package com.efkrdnz.magical.magic.kinesis.chaos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.Strike;
import org.junit.jupiter.api.Test;

/** What fills the Chaos, what empties it, and what Mayhem does to it. */
class ChaosMeterTest {
    @Test
    void aBlowIsWorthItsPowerABodyAndNoBlowIsWorthTooMuch() {
        assertEquals(7.0D, ChaosMeter.worth(Strike.PUNCH, 1), 1.0E-9D);
        assertEquals(14.0D, ChaosMeter.worth(Strike.PUNCH, 2), 1.0E-9D);
        assertEquals(ChaosMeter.MOST_A_BLOW, ChaosMeter.worth(Strike.SLAM, 8), 1.0E-9D);
        assertEquals(0.0D, ChaosMeter.worth(Strike.SLAM, 0), 1.0E-9D);
        assertTrue(ChaosMeter.worth(Strike.UPPERCUT, 1) > ChaosMeter.worth(Strike.PUNCH, 1));
    }

    @Test
    void aFightFillsItAndItIsNeverMoreThanFull() {
        ChaosMeter meter = ChaosMeter.EMPTY;
        int punches = 0;
        while (!meter.isFull()) {
            meter = meter.struck(Strike.PUNCH, 1);
            punches++;
        }
        assertEquals(15, punches, "a full meter is a fight, not a blow");
        assertEquals(ChaosMeter.FULL, meter.killed().chaos(), 1.0E-9D);
        assertEquals(ChaosMeter.PER_KILL, ChaosMeter.EMPTY.killed().chaos(), 1.0E-9D);
    }

    @Test
    void itEbbsOnlyOnceTheFightingHasStopped() {
        ChaosMeter meter = new ChaosMeter(50.0D, 0, false);
        for (int i = 0; i < ChaosMeter.CALM_AFTER; i++) {
            meter = meter.tick(ChaosMeter.RAGE_TICKS);
        }
        assertEquals(50.0D, meter.chaos(), 1.0E-9D, "nothing goes in the first few seconds");
        meter = meter.tick(ChaosMeter.RAGE_TICKS);
        assertEquals(50.0D - ChaosMeter.EBB, meter.chaos(), 1.0E-9D);
        assertEquals(0, meter.struck(Strike.PUNCH, 1).calm(), "a blow starts the quiet over");
        assertEquals(meter, meter.struck(Strike.PUNCH, 0), "a blow that met nothing is nothing");
    }

    @Test
    void mayhemWantsAFullMeterAndBurnsItDown() {
        assertFalse(new ChaosMeter(99.0D, 0, false).rage().raging());
        ChaosMeter rage = new ChaosMeter(ChaosMeter.FULL, 0, false).rage();
        assertTrue(rage.raging());
        int ticks = 0;
        while (rage.raging()) {
            rage = rage.tick(ChaosMeter.RAGE_TICKS);
            ticks++;
        }
        assertEquals(ChaosMeter.RAGE_TICKS, ticks);
        assertEquals(ChaosMeter.EMPTY, rage);
    }

    @Test
    void inMayhemABlowAddsNothingAndAKillFeedsIt() {
        ChaosMeter rage = new ChaosMeter(60.0D, 0, true);
        assertEquals(60.0D, rage.struck(Strike.SLAM, 4).chaos(), 1.0E-9D);
        assertEquals(60.0D + ChaosMeter.FED, rage.killed().chaos(), 1.0E-9D);
        assertTrue(rage.killed().raging());
        ChaosMeter quenched = rage.quench();
        assertFalse(quenched.raging());
        assertEquals(60.0D, quenched.chaos(), 1.0E-9D, "what is left is kept, but it has to be filled again");
    }

    @Test
    void whatCannotBeIsNot() {
        assertEquals(0.0D, new ChaosMeter(Double.NaN, -3, false).chaos(), 1.0E-9D);
        assertEquals(ChaosMeter.FULL, new ChaosMeter(500.0D, 0, false).chaos(), 1.0E-9D);
        assertEquals(0, new ChaosMeter(5.0D, -3, false).calm());
    }
}
