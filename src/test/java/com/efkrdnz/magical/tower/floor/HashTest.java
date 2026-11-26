package com.efkrdnz.magical.tower.floor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HashTest {
    @Test
    void theSameInputsGiveTheSameValue() {
        assertEquals(Hash.of(7L, 3, -4, 11L), Hash.of(7L, 3, -4, 11L));
    }

    @Test
    void neighbouringCoordinatesAndSeedsDisagree() {
        assertNotEquals(Hash.of(1L, 0, 0, 0L), Hash.of(1L, 1, 0, 0L));
        assertNotEquals(Hash.of(1L, 0, 0, 0L), Hash.of(1L, 0, 1, 0L));
        assertNotEquals(Hash.of(1L, 0, 0, 0L), Hash.of(2L, 0, 0, 0L));
        assertNotEquals(Hash.of(1L, 0, 0, 0L), Hash.of(1L, 0, 0, 1L));
    }

    @Test
    void unitStaysInsideZeroToOne() {
        for (int i = 0; i < 10000; i++) {
            double u = Hash.unit(42L, i, -i, 5L);
            assertTrue(u >= 0.0D && u < 1.0D, "unit " + u);
        }
    }

    @Test
    void belowCoversItsWholeRange() {
        boolean[] seen = new boolean[6];
        for (int i = 0; i < 1000; i++) {
            seen[Hash.below(9L, i, 0, 1L, 6)] = true;
        }
        for (boolean hit : seen) {
            assertTrue(hit);
        }
    }
}
