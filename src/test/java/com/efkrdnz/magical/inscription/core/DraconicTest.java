package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DraconicTest {
    @Test
    void twentySixSymbolsEachALineAndArcsAndNoTwoAlike() {
        Set<String> seen = new HashSet<>();
        for (char letter = 'A'; letter <= 'Z'; letter++) {
            List<float[]> symbol = Draconic.symbol(letter);
            assertTrue(symbol.size() >= 2, letter + " has a line and an arc");
            assertEquals(4, symbol.get(0).length, letter + " starts with one straight line");
            for (int i = 1; i < symbol.size(); i++) {
                assertTrue(symbol.get(i).length > 4, letter + " has arcs after its line");
            }
            StringBuilder key = new StringBuilder();
            symbol.forEach(points -> key.append(Arrays.toString(points)));
            assertTrue(seen.add(key.toString()), letter + " is drawn like another letter");
        }
        assertEquals(26, seen.size());
        assertTrue(Draconic.symbol('3').isEmpty());
    }

    @Test
    void aSpellIsCalledByItsLastName() {
        assertEquals("STORMRING", Draconic.wordOf("magical:storm_ring"));
        assertEquals("NEEDLE", Draconic.wordOf("needle"));
        assertEquals(Draconic.MAX_LETTERS, Draconic.word("abcdefghijklmnopqrstuvwxyz").length());
    }

    @Test
    void theRingStaysInsideItself() {
        for (String word : List.of("A", "GLINT", "STORMRING", "ABCDEFGHIJKL")) {
            List<float[]> ring = Draconic.ring(word);
            assertTrue(ring.size() > word.length() * 2, word);
            for (float[] points : ring) {
                for (int i = 0; i + 1 < points.length; i += 2) {
                    assertTrue(Math.hypot(points[i], points[i + 1]) <= 1.35, word + " reaches out of its ring");
                }
            }
        }
        assertTrue(Draconic.ring("").isEmpty());
    }

    @Test
    void lettersInARingDoNotOverlap() {
        for (int n = 2; n <= Draconic.MAX_LETTERS; n++) {
            double apart = 2 * Math.sin(Math.PI / n);
            assertTrue(Draconic.letterRadius(n) * 2 < apart, n + " letters touch");
        }
    }
}
