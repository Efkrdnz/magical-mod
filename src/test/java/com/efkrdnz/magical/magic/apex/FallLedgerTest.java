package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A fall toward the core is billed on landing, by the blocks closed, three of them free. */
class FallLedgerTest {
    private static final double EPS = 1.0E-9D;

    @Test
    void theFirstThreeBlocksAreFree() {
        assertEquals(0.0D, FallLedger.damage(0.0D, 520.0D), EPS);
        assertEquals(0.0D, FallLedger.damage(3.0D, 520.0D), EPS);
        assertEquals(0.012D * 520.0D, FallLedger.damage(4.0D, 520.0D), EPS);
    }

    @Test
    void twentyBlocksIsAHundredAndSixAndNoLandingPassesAQuarterOfD() {
        assertEquals(106.08D, FallLedger.damage(20.0D, 520.0D), EPS);
        assertEquals(130.0D, FallLedger.damage(30.0D, 520.0D), EPS, "a quarter of D from about twenty-four blocks on");
        assertEquals(130.0D, FallLedger.damage(150.0D, 520.0D), EPS, "however far a field a hundred and fifty across drops a body");
    }

    @Test
    void aLandingIsBilledOnceForAllOfTheWayIn() {
        FallLedger.Track track = new FallLedger.Track();
        assertEquals(0.0D, track.step(30.0D, true), EPS, "standing: the baseline");
        assertEquals(0.0D, track.step(30.0D, false), EPS, "lifted off");
        assertTrue(track.airborne());
        assertEquals(0.0D, track.step(20.0D, false), EPS);
        assertEquals(0.0D, track.step(10.0D, false), EPS);
        assertEquals(27.0D, track.step(3.0D, true), EPS, "landed on the core: 30 to 3");
        assertFalse(track.airborne());
        assertEquals(0.0D, track.step(3.0D, true), EPS, "held there, it does not land again");
    }

    @Test
    void aBodyThrownOutIsBilledFromTheFarthestItGot() {
        FallLedger.Track track = new FallLedger.Track();
        track.step(5.0D, true);
        track.step(9.0D, false);
        track.step(18.0D, false);
        track.step(12.0D, false);
        assertEquals(13.0D, track.step(5.0D, true), EPS);
    }

    @Test
    void movingAwayFromTheCoreAndLandingCostsNothing() {
        FallLedger.Track track = new FallLedger.Track();
        track.step(5.0D, true);
        track.step(8.0D, false);
        assertEquals(0.0D, track.step(12.0D, true), EPS);
    }
}
