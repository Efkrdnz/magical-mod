package com.efkrdnz.magical.magic.kinesis.soul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CordTest {
    @Test
    void slackCostsNothingAndTheEndOfItSnaps() {
        assertEquals(0.0D, Cord.pain(Cord.SLACK));
        assertEquals(0.0D, Cord.strain(2.0D));
        assertFalse(Cord.snaps(Cord.LENGTH - 0.01D));
        assertTrue(Cord.snaps(Cord.LENGTH));
        assertEquals(1.0D, Cord.strain(Cord.LENGTH + 5.0D));
    }

    @Test
    void fartherHurtsMoreAndNeverPastTheEnd() {
        assertTrue(Cord.pain(Cord.SLACK + 3.0D) < Cord.pain(Cord.SLACK + 7.0D));
        assertEquals(Cord.pain(Cord.LENGTH), Cord.pain(Cord.LENGTH + 10.0D));
    }

    @Test
    void theCrownIsWhereTheHandHasItAndTheFeetAreDrawnBack() {
        for (double strain = 0.0D; strain <= 1.0D; strain += 0.25D) {
            assertEquals(0.0D, Cord.drawn(1.0D, strain), 1.0E-9D);
            assertTrue(Cord.drawn(0.0D, strain) > Cord.drawn(0.5D, strain));
            assertTrue(Cord.drawn(0.0D, strain) < 1.0D, "the feet never reach the body they left");
        }
        assertTrue(Cord.drawn(0.2D, 1.0D) > Cord.drawn(0.2D, 0.0D));
    }
}
