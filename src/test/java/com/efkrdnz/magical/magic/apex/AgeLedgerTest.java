package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.apex.ApexDecay.Ground;
import org.junit.jupiter.api.Test;

class AgeLedgerTest {
    @Test
    void groundAlreadyDustIsInertAndSparesNobody() {
        AgeLedger ledger = new AgeLedger(10);
        ledger.record(3, -2, Ground.AT_END);
        assertTrue(ledger.inert(3, -2));
        assertTrue(ledger.skip(3, -2));
        assertFalse(ledger.spares(3, -2), "a desert is not a ward");
    }

    @Test
    void groundThisCastFinishedSparesItsBodies() {
        AgeLedger ledger = new AgeLedger(10);
        ledger.record(1, 1, Ground.AGED);
        ledger.record(1, 1, Ground.AGED);
        assertFalse(ledger.spares(1, 1));
        assertFalse(ledger.skip(1, 1));
        ledger.record(1, 1, Ground.ENDED);
        assertTrue(ledger.spares(1, 1));
        assertTrue(ledger.skip(1, 1));
        assertEquals(3, ledger.steps(1, 1));
        ledger.record(1, 1, Ground.AT_END);
        assertFalse(ledger.inert(1, 1), "dust this cast made is not inert on a later read");
        assertTrue(ledger.spares(1, 1));
    }

    @Test
    void anUnloadedReadLeavesNoTrace() {
        AgeLedger ledger = new AgeLedger(4);
        ledger.record(0, 0, Ground.UNLOADED);
        ledger.record(0, 0, Ground.AT_END);
        assertTrue(ledger.inert(0, 0), "the first real read still counts as first");
    }

    @Test
    void outsideTheGridNothingIsSpared() {
        AgeLedger ledger = new AgeLedger(4);
        assertFalse(ledger.inside(5, 0));
        ledger.record(5, 0, Ground.ENDED);
        assertFalse(ledger.spares(5, 0));
        assertFalse(ledger.spares(-40, 7));
    }

    @Test
    void stepsCountUpToSeven() {
        AgeLedger ledger = new AgeLedger(2);
        for (int i = 0; i < 12; i++) {
            ledger.record(-2, 2, Ground.AGED);
        }
        assertEquals(AgeLedger.STEPS, ledger.steps(-2, 2));
        assertFalse(ledger.ended(-2, 2));
    }
}
