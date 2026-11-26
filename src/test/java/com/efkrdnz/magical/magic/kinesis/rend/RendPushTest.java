package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RendPushTest {
    @Test
    void itIsDrawnBackAndThenShovedRightThrough() {
        assertEquals(0.0D, RendPush.along(0.0D, 3.0D), 1.0E-9D);
        assertEquals(-RendPush.BACK, RendPush.along(RendPush.SHOVE, 3.0D), 1.0E-9D);
        assertEquals(3.0D, RendPush.along(RendPush.THROUGH, 3.0D), 1.0E-9D);
        assertEquals(3.0D, RendPush.along(40.0D, 3.0D), 1.0E-9D, "and stays there");
        double before = -RendPush.BACK;
        for (double t = RendPush.SHOVE; t <= RendPush.THROUGH; t += 0.25D) {
            double at = RendPush.along(t, 3.0D);
            assertTrue(at >= before, "a shove does not go back");
            before = at;
        }
    }

    @Test
    void theHandsFollowThroughAndComeBack() {
        assertEquals(0.0D, RendPush.follow(RendPush.THROUGH), 1.0E-9D);
        assertTrue(RendPush.follow(RendPush.THROUGH + 2) > 0.8D);
        assertEquals(0.0D, RendPush.follow(RendPush.DONE), 1.0E-9D);
    }

    @Test
    void anOpeningTakesWhatIsPushedIntoIt() {
        for (double across : new double[] {0.25D, 0.6D, 1.4D, 3.0D, 6.0D}) {
            assertTrue(RendPush.width(across) > across, "no room for " + across);
            assertTrue(RendPush.height(across) > across);
        }
        assertTrue(RendPush.width(50.0D) <= 9.0D, "it is not a gate");
    }
}
