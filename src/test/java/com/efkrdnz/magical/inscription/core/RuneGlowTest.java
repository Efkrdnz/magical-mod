package com.efkrdnz.magical.inscription.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A forge rune burns: bright on any plate, always moving, in a colour that says what kind it is. */
class RuneGlowTest {
    private static int brightest(int rgb) {
        return Math.max(rgb >> 16 & 0xFF, Math.max(rgb >> 8 & 0xFF, rgb & 0xFF));
    }

    @Test
    void everyRuneIsBrightEnoughToReadOnTheDarkestPlateWhenever() {
        for (int rune = 0; rune < RuneIndex.size(); rune++) {
            for (int tick = 0; tick < 2000; tick += 7) {
                for (int cell = 0; cell < 30; cell += 3) {
                    int rgb = RuneGlow.colour(rune, tick, cell);
                    assertTrue(brightest(rgb) >= RuneGlow.LEAST_BRIGHT, RuneIndex.id(rune) + " at " + tick + ": " + Integer.toHexString(rgb));
                }
            }
        }
    }

    @Test
    void itsColourMovesWithTimeAndAlongTheLine() {
        int rune = RuneIndex.of("slash");
        Set<Integer> seen = new HashSet<>();
        for (int tick = 0; tick < 200; tick += 10) {
            seen.add(RuneGlow.colour(rune, tick, 4));
        }
        assertTrue(seen.size() > 10, "it shifts over ten seconds: " + seen.size() + " colours");
        assertNotEquals(RuneGlow.colour(rune, 50, 3), RuneGlow.colour(rune, 50, 4), "and runs along the line as a wave");
    }

    @Test
    void eachKindHasAColourOfItsOwn() {
        Set<Integer> kinds = new HashSet<>();
        for (String id : new String[] {"mythic", "slash", "keen", "reach", "fork"}) {
            kinds.add(RuneGlow.base(RuneIndex.of(id)));
        }
        assertEquals(5, kinds.size());
        assertNotEquals(RuneGlow.base(RuneIndex.of("fire")), RuneGlow.base(RuneIndex.of("frost")));
    }

    @Test
    void reducedMotionHoldsOneFrame() {
        double still = RuneGlow.time(12345.0D, true);
        assertEquals(RuneGlow.time(999.0D, true), still);
        assertEquals(12345.0D, RuneGlow.time(12345.0D, false));
    }

    @Test
    void itBreathesWithinItsBoundsAndItsMotesGoRound() {
        for (int tick = 0; tick < 500; tick++) {
            float breath = RuneGlow.breath(tick, tick % 13);
            assertTrue(breath >= 0.55F - 1.0E-4F && breath <= 1.0F + 1.0E-4F, Float.toString(breath));
            float turn = RuneGlow.orbit(tick, 2, tick % 2);
            assertTrue(turn >= 0.0F && turn < 1.0F, Float.toString(turn));
        }
    }

    @Test
    void theColourArithmeticGoesThereAndBack() {
        for (int rgb : new int[] {0xFF0000, 0x00FF00, 0x0000FF, 0xFFD25A, 0x8FD0FF, 0x123456}) {
            float[] hsv = RuneGlow.hsv(rgb);
            int back = RuneGlow.hsv(hsv[0], hsv[1], hsv[2]);
            for (int shift : new int[] {16, 8, 0}) {
                assertTrue(Math.abs((back >> shift & 0xFF) - (rgb >> shift & 0xFF)) <= 1, Integer.toHexString(rgb) + " " + Integer.toHexString(back));
            }
        }
    }
}
