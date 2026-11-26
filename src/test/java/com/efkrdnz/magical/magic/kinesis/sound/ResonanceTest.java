package com.efkrdnz.magical.magic.kinesis.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ResonanceTest {
    @Test
    void everyKindHasOneNoteAndItHasToBeLookedFor() {
        Set<Integer> notes = new HashSet<>();
        for (int i = 0; i < 600; i++) {
            int note = Resonance.noteOf("minecraft:thing_" + i);
            assertEquals(note, Resonance.noteOf("minecraft:thing_" + i));
            assertTrue(note >= 0 && note < Resonance.NOTES, "note " + note);
            assertTrue(Math.abs(note - Resonance.START) >= 3, "it began on it: " + note);
            notes.add(note);
        }
        assertEquals(Resonance.NOTES - 5, notes.size(), "some note is nobody's");
    }

    @Test
    void theNearerTheSlowerItBeats() {
        for (int off = 2; off < 20; off++) {
            assertTrue(Resonance.beat(off, 0) <= Resonance.beat(off - 1, 0));
        }
        assertEquals(0, Resonance.beat(9, 9));
        assertEquals(1, Resonance.gain(9, 9));
        assertEquals(0, Resonance.gain(8, 9));
        assertTrue(Resonance.gain(5, 9) < 0);
    }

    @Test
    void itStaysOnTheScale() {
        assertEquals(0, Resonance.step(0, -1));
        assertEquals(Resonance.NOTES - 1, Resonance.step(Resonance.NOTES - 1, 1));
    }
}
