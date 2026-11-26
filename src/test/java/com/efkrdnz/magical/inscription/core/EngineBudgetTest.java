package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A plate cut full, with slots looking for a way every step. */
class EngineBudgetTest {
    private static final double BUDGET_MILLIS = 0.1;

    @Test
    void aFullPlateStepsInTime() {
        PlateKind plate = PlateKind.SLAB;
        Mark[] marks = new Mark[plate.cells()];
        MarkKind[] kinds = {MarkKind.CAPACITOR, MarkKind.JUNCTION, MarkKind.GAP, MarkKind.RESISTOR, MarkKind.CONTACT, MarkKind.INDUCTOR};
        int parts = 0;
        for (int y = 0; y < plate.height(); y++) {
            for (int x = 0; x < plate.width(); x++) {
                boolean part = (x + y * 2) % 3 == 0 && parts < Design.MAX_PARTS;
                MarkKind kind = kinds[parts % kinds.length];
                parts += part ? 1 : 0;
                marks[plate.cell(x, y)] = part ? Mark.of(kind, Facing.of(x + y), 1) : Mark.conduit(15);
            }
        }
        Circuit circuit = Circuit.compile(Design.of(plate, marks));
        CircuitState state = CircuitState.charged(circuit);
        for (int i = 0; i < 4000; i++) {
            state = Engine.step(circuit, state, Trigger.BUTTON.bit()).state();
        }
        long best = Long.MAX_VALUE;
        for (int round = 0; round < 20; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < 200; i++) {
                state = Engine.step(circuit, state, Trigger.BUTTON.bit()).state();
            }
            best = Math.min(best, System.nanoTime() - start);
        }
        double millis = best / 200 / 1.0E6;
        assertTrue(millis < BUDGET_MILLIS, millis + " ms a step, " + circuit.parts().size() + " parts, " + circuit.nets() + " nets");
        System.out.println("inscription step " + millis + " ms, " + circuit.parts().size() + " parts, " + circuit.nets() + " nets");
    }

    /** Two hundred plates cut at random, as full as they may be, with every part fighting every other. */
    @Test
    void noPlateTakesLong() {
        java.util.Random random = new java.util.Random(11);
        for (int i = 0; i < 200; i++) {
            Circuit circuit = Circuit.compile(anything(random));
            if (circuit.nets() > Design.MAX_NETS) {
                continue;
            }
            CircuitState state = CircuitState.charged(circuit);
            long best = Long.MAX_VALUE;
            for (int round = 0; round < 4; round++) {
                state = CircuitState.charged(circuit);
                long start = System.nanoTime();
                for (int step = 0; step < 100; step++) {
                    state = Engine.step(circuit, state, random.nextInt()).state();
                }
                best = Math.min(best, System.nanoTime() - start);
            }
            assertTrue(best / 100 / 1.0E6 < BUDGET_MILLIS * 2, best / 100 / 1.0E6 + " ms a step");
        }
    }

    private static Design anything(java.util.Random random) {
        PlateKind plate = PlateKind.SLAB;
        Mark[] marks = new Mark[plate.cells()];
        MarkKind[] kinds = MarkKind.values();
        int parts = 0;
        for (int cell = 0; cell < marks.length; cell++) {
            MarkKind kind = kinds[random.nextInt(kinds.length)];
            if (!kind.metal() && parts++ >= Design.MAX_PARTS || random.nextInt(4) == 0) {
                kind = MarkKind.CONDUIT;
            }
            marks[cell] = kind == MarkKind.CONDUIT ? Mark.conduit(15)
                    : Mark.of(kind, Facing.of(random.nextInt(4)), kind == MarkKind.LETTER ? 'A' : random.nextInt(6));
        }
        return Design.of(plate, marks);
    }
}
