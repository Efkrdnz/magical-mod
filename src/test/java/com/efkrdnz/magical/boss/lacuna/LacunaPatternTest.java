package com.efkrdnz.magical.boss.lacuna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class LacunaPatternTest {

    @Test
    void everyPhaseIsLearnableAndOnlyTheLaterOnesBringTheirMoves() {
        assertEquals(LacunaPattern.Phase.FIRST, LacunaPattern.Phase.of(1.0));
        assertEquals(LacunaPattern.Phase.SECOND, LacunaPattern.Phase.of(0.5));
        assertEquals(LacunaPattern.Phase.THIRD, LacunaPattern.Phase.of(0.2));
        EnumSet<LacunaPattern.Move> first = EnumSet.copyOf(LacunaPattern.rotation(LacunaPattern.Phase.FIRST));
        assertTrue(!first.contains(LacunaPattern.Move.RIFT) && !first.contains(LacunaPattern.Move.ECHO));
        assertTrue(LacunaPattern.rotation(LacunaPattern.Phase.SECOND).contains(LacunaPattern.Move.RIFT));
        assertTrue(LacunaPattern.rotation(LacunaPattern.Phase.THIRD).contains(LacunaPattern.Move.ECHO));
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

    @Test
    void theWallCracksThenBreaks() {
        assertEquals(0.0, Ending.crack(0));
        assertEquals(0.5, Ending.crack(Ending.LENGTH / 2), 1e-9);
        assertEquals(1.0, Ending.crack(Ending.LENGTH));
        assertTrue(Ending.done(Ending.LENGTH));
        assertTrue(!Ending.done(Ending.LENGTH - 1));
    }
}
