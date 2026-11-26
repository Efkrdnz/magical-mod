package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.efkrdnz.magical.machine.core.RelaySignal;
import org.junit.jupiter.api.Test;

class RelaySignalTest {
    @Test
    void aPoweredContactLightsTheEndAndTheRelay() {
        Rig rig = Rig.of(Rig.rows(">=/=o"), 2, 0, Rig.on(Trigger.POWERED)).run(3);
        assertEquals(0, RelaySignal.strength(rig.circuit, rig.state));
        rig.close(Trigger.POWERED).run(1);
        assertEquals(RelaySignal.FULL, RelaySignal.strength(rig.circuit, rig.state));
        rig.open(Trigger.POWERED).run(1);
        assertEquals(0, RelaySignal.strength(rig.circuit, rig.state));
    }

    @Test
    void aNormallyClosedOneInverts() {
        Rig rig = Rig.of(Rig.rows(">=/=o"), 2, 0, Rig.onUnless(Trigger.POWERED)).run(3);
        assertEquals(RelaySignal.FULL, RelaySignal.strength(rig.circuit, rig.state));
        rig.close(Trigger.POWERED).run(1);
        assertEquals(0, RelaySignal.strength(rig.circuit, rig.state));
    }

    @Test
    void anExhaustIsNotAnOutput() {
        Rig rig = Rig.of(Rig.rows(">=/=<"), 2, 0, Rig.on(Trigger.POWERED)).close(Trigger.POWERED).run(3);
        assertEquals(0, RelaySignal.strength(rig.circuit, rig.state));
    }
}
