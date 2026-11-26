package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DwarfishTest {
    @Test
    void everyLetterAndDigitIsItsOwn() {
        Set<String> seen = new HashSet<>();
        String all = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-";
        for (char c : all.toCharArray()) {
            assertTrue(Dwarfish.has(c), "no " + c);
            float[][] lines = Dwarfish.lines(c).clone();
            Arrays.sort(lines, Comparator.comparing(Arrays::toString));
            assertTrue(seen.add(Arrays.deepToString(lines)), c + " is drawn as another is");
        }
    }

    @Test
    void everyLineReachesFromBarToBar() {
        for (char c : Dwarfish.all()) {
            for (float[] line : Dwarfish.lines(c)) {
                assertTrue(line[0] == 0.0F && line[2] == 1.0F, "" + c);
                assertTrue(Math.min(line[1], line[3]) >= Dwarfish.TOP - 1.0E-4F, "" + c);
                assertTrue(Math.max(line[1], line[3]) <= Dwarfish.BOTTOM + 1.0E-4F, "" + c);
            }
        }
    }
}
