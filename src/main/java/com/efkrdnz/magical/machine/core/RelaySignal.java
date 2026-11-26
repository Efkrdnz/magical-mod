package com.efkrdnz.magical.machine.core;

import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.CircuitState;

/** What a relay puts out: a full signal while any End of its circuit is lit, and nothing otherwise. */
public final class RelaySignal {
    public static final int FULL = 15;

    private RelaySignal() {
    }

    public static boolean on(Circuit circuit, CircuitState state) {
        for (int net = 0; net < circuit.nets(); net++) {
            if (circuit.ended(net) && state.lit(net)) {
                return true;
            }
        }
        return false;
    }

    public static int strength(Circuit circuit, CircuitState state) {
        return on(circuit, state) ? FULL : 0;
    }
}
