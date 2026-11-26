package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A NOT fed by itself is a clock. */
class ClockTest {
    private static List<Integer> risings(int resistance, int steps) {
        Rig rig = Rig.of(Rig.rows(
                "  ┌=r=┐  ",
                "  │   │  ",
                ">=+===|=<"), 2, 2, Rig.value(1), 4, 0, Rig.value(resistance));
        List<Integer> risings = new ArrayList<>();
        boolean was = false;
        for (int step = 1; step <= steps; step++) {
            boolean is = rig.run(1).live(2, 1);
            if (is && !was) {
                risings.add(step);
            }
            was = is;
        }
        return risings;
    }

    @Test
    void itsPeriodIsItsDelayAndFourSteps() {
        for (int resistance : new int[] {1, 2, 5, 9}) {
            List<Integer> risings = risings(resistance, 260);
            for (int i = 1; i < risings.size(); i++) {
                assertEquals(resistance * Engine.STEPS_A_UNIT + 4, risings.get(i) - risings.get(i - 1), "R " + resistance);
            }
            assertEquals(true, risings.size() >= 4);
        }
    }
}
