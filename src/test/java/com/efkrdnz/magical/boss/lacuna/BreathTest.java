package com.efkrdnz.magical.boss.lacuna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class BreathTest {

    @Test
    void aBreathStartsAndEndsAtRestAndHoldsItsTarget() {
        assertEquals(Breath.REST, Breath.factorAt(Breath.REST, Breath.IN, 0), 1e-12);
        assertEquals(Breath.REST, Breath.factorAt(Breath.REST, Breath.IN, Breath.LENGTH), 1e-12);
        for (int age = Breath.DRAW; age < Breath.DRAW + Breath.HOLD; age++) {
            assertEquals(Breath.IN, Breath.factorAt(Breath.REST, Breath.IN, age), 1e-12);
        }
        assertEquals(Breath.OUT, Breath.factorAt(Breath.REST, Breath.OUT, Breath.DRAW + 1), 1e-12);
        assertTrue(Breath.done(Breath.LENGTH));
    }

    @Test
    void theFactorMovesOneWayAndFastestInTheMiddle() {
        double last = Breath.REST;
        double fastest = 0.0;
        int fastestAt = -1;
        for (int age = 1; age <= Breath.DRAW; age++) {
            double now = Breath.factorAt(Breath.REST, Breath.OUT, age);
            assertTrue(now >= last, "a breath out only grows while it draws");
            double step = Math.log(now / last);
            if (step > fastest) {
                fastest = step;
                fastestAt = age;
            }
            last = now;
        }
        assertTrue(Math.abs(fastestAt - Breath.DRAW / 2) <= 1, "the rush is in the middle, not at the ends");
    }

    @Test
    void inAndOutAreTheSameSizeOfChange() {
        // Geometric: a halving and a doubling take the same share at the same tick.
        for (int age = 0; age <= Breath.LENGTH; age += 7) {
            double in = Breath.factorAt(Breath.REST, Breath.IN, age) / Breath.REST;
            double out = Breath.factorAt(Breath.REST, Breath.OUT, age) / Breath.REST;
            assertEquals(1.0, in * out, 1e-12);
        }
    }

    @Test
    void theEndingCracksThenGrowsEveryoneWhole() {
        assertEquals(0.0, Ending.crack(0));
        assertEquals(1.0, Ending.crack(Ending.CRACK));
        assertEquals(Breath.REST, Ending.factorAt(Breath.REST, Ending.CRACK), 1e-12);
        assertEquals(Diminution.WHOLE, Ending.factorAt(Breath.REST, Ending.LENGTH), 1e-12);
        double last = 0.0;
        for (int age = 0; age <= Ending.LENGTH; age++) {
            double now = Ending.factorAt(Breath.REST, age);
            assertTrue(now >= last);
            last = now;
        }
    }

    @Test
    void everyPhaseIsLearnableAndOnlyTheLaterOnesBringTheirMoves() {
        assertEquals(LacunaPattern.Phase.FIRST, LacunaPattern.Phase.of(1.0));
        assertEquals(LacunaPattern.Phase.SECOND, LacunaPattern.Phase.of(0.5));
        assertEquals(LacunaPattern.Phase.THIRD, LacunaPattern.Phase.of(0.2));
        EnumSet<LacunaPattern.Move> first = EnumSet.copyOf(LacunaPattern.rotation(LacunaPattern.Phase.FIRST));
        assertTrue(!first.contains(LacunaPattern.Move.KAIJU) && !first.contains(LacunaPattern.Move.UNSCALE));
        assertTrue(LacunaPattern.rotation(LacunaPattern.Phase.SECOND).contains(LacunaPattern.Move.KAIJU));
        assertTrue(LacunaPattern.rotation(LacunaPattern.Phase.THIRD).contains(LacunaPattern.Move.UNSCALE));
        for (LacunaPattern.Phase phase : LacunaPattern.Phase.values()) {
            var rotation = LacunaPattern.rotation(phase);
            assertTrue(rotation.contains(LacunaPattern.Move.BREATHE_IN) && rotation.contains(LacunaPattern.Move.BREATHE_OUT));
            for (int i = 0; i < rotation.size(); i++) {
                // Two breaths never follow each other: a breath must be seen to end.
                boolean breath = rotation.get(i).name().startsWith("BREATHE");
                boolean next = rotation.get((i + 1) % rotation.size()).name().startsWith("BREATHE");
                assertTrue(!(breath && next));
            }
            assertEquals(rotation.get(0), LacunaPattern.at(phase, rotation.size()));
        }
    }
}
