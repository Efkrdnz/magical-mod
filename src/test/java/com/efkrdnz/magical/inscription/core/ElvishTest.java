package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ElvishTest {
    @Test
    void everyLetterItKnowsIsDrawnAndNoTwoAlike() {
        Set<String> seen = new HashSet<>();
        for (char letter : Elvish.KNOWN.toCharArray()) {
            assertTrue(Elvish.has(letter), "knows " + letter);
            assertTrue(Elvish.width(letter) > 0, "a width for " + letter);
            if (letter == ' ') {
                continue;
            }
            float[][] lines = Elvish.lines(letter);
            assertTrue(lines.length > 0, "lines for " + letter);
            assertTrue(seen.add(Arrays.deepToString(lines)), letter + " is drawn like another letter");
        }
    }

    @Test
    void noLetterReachesFurtherThanItSays() {
        for (char letter : Elvish.KNOWN.toCharArray()) {
            for (float[] stroke : Elvish.strokes(letter)) {
                for (int i = 1; i < stroke.length; i += 2) {
                    assertTrue(Math.abs(stroke[i]) <= Elvish.REACH, letter + " reaches " + stroke[i]);
                }
            }
        }
    }

    @Test
    void smoothingKeepsWhereAStrokeStartsAndEnds() {
        for (char letter : Elvish.KNOWN.toCharArray()) {
            float[][] lines = Elvish.lines(letter);
            float[][] strokes = Elvish.strokes(letter);
            assertEquals(lines.length, strokes.length);
            for (int i = 0; i < lines.length; i++) {
                assertEquals(lines[i][0], strokes[i][0], 1e-5);
                assertEquals(lines[i][lines[i].length - 1], strokes[i][strokes[i].length - 1], 1e-5);
            }
        }
    }

    @Test
    void cleaningKeepsOnlyWhatCanBeWritten() {
        assertEquals("KEEP IT", Elvish.clean("keep~ it", 32));
        assertEquals("ABC", Elvish.clean("abcdef", 3));
        assertFalse(Elvish.has('#'));
    }
}
