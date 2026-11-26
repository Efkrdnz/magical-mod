package com.efkrdnz.magical.magic.kinesis.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.HandPair;
import org.junit.jupiter.api.Test;

class BarrageTest {
    @Test
    void theOtherHandInTimeGoesOn() {
        Barrage first = Barrage.NONE.snap(HandPair.LEFT, 100);
        assertEquals(0, first.count());
        assertEquals(1, first.snap(HandPair.RIGHT, 100 + Barrage.IN_TIME).count());
        assertEquals(0, first.snap(HandPair.RIGHT, 101 + Barrage.IN_TIME).count());
        assertEquals(0, first.snap(HandPair.LEFT, 104).count(), "the same hand went on");
    }

    @Test
    void theEighthIsTheAccentAndItStartsOver() {
        Barrage barrage = Barrage.NONE;
        float last = 0.0F;
        for (int i = 0; i < 8; i++) {
            barrage = barrage.snap(i % 2 == 0 ? HandPair.LEFT : HandPair.RIGHT, 100 + i * 4);
            assertTrue(barrage.pitch() > last, "it did not climb");
            last = barrage.pitch();
            assertEquals(i == 7, barrage.isAccent());
        }
        assertEquals(2.5F, barrage.share());
        assertTrue(barrage.reach() > 1.0D);
        barrage = barrage.snap(HandPair.LEFT, 140);
        assertEquals(0, barrage.count());
        assertFalse(barrage.isAccent());
        assertEquals(1.0F, barrage.share());
    }

    @Test
    void itsPitchIsOneTheGamePlays() {
        Barrage barrage = Barrage.NONE;
        for (int i = 0; i < 8; i++) {
            barrage = barrage.snap(i % 2 == 0 ? HandPair.LEFT : HandPair.RIGHT, i);
            assertTrue(barrage.pitch() >= 0.5F && barrage.pitch() <= 2.01F, "pitch " + barrage.pitch());
            assertTrue(barrage.note() >= 0 && barrage.note() <= 24);
        }
    }
}
