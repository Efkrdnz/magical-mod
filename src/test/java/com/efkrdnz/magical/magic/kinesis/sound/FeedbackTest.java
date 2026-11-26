package com.efkrdnz.magical.magic.kinesis.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FeedbackTest {
    @Test
    void itComesBackSoonerAndSooner() {
        int last = 0;
        int gap = 99;
        int first = 0;
        for (int t = 1; t <= Feedback.BREAKS; t++) {
            if (Feedback.strikes(t)) {
                first = first == 0 ? t : first;
                if (last > 0) {
                    assertTrue(t - last <= gap + 1, "it slowed at " + t);
                    gap = t - last;
                }
                last = t;
            }
        }
        assertTrue(first >= 8 && first <= 12, "the first came back at " + first);
        assertTrue(gap <= 2, "the last took " + gap);
    }

    @Test
    void itIsBetweenThePalms() {
        for (double t = 0.0D; t < Feedback.BREAKS; t += 0.25D) {
            assertTrue(Math.abs(Feedback.across(t)) <= 1.0D);
            assertTrue(Math.abs(SoundPose.between(t).x) < SoundPose.apart(Feedback.charge(t)));
            assertTrue(Feedback.pitch(t) >= 0.5F && Feedback.pitch(t) <= 2.0F);
        }
        assertEquals(-1.0D, Feedback.across(0.0D), 1.0E-6D);
    }

    @Test
    void itIsFullAndThenItStrains() {
        assertEquals(0.0F, Feedback.charge(0));
        assertEquals(1.0F, Feedback.charge(Feedback.FULL));
        assertEquals(0.0F, Feedback.strain(Feedback.FULL));
        assertEquals(1.0F, Feedback.strain(Feedback.BREAKS));
    }
}
