package com.efkrdnz.magical.client.kinesis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The wheel fits every GUI vanilla can make, and the mouse picks the entry it points at. */
class HoldWheelLayoutTest {
    private static final int[][] SIZES = {{320, 240}, {384, 216}, {427, 240}, {480, 270}, {640, 360}, {960, 540}, {1280, 720}};

    @Test
    void everythingFitsOnTheSmallestScreen() {
        for (int[] size : SIZES) {
            if (size[1] < 216) {
                continue;
            }
            HoldWheelLayout layout = HoldWheelLayout.of(size[0], size[1]);
            for (int n = 1; n <= 12; n++) {
                for (int i = 0; i < n; i++) {
                    int[] at = layout.spot(i, n);
                    int half = HoldWheelLayout.SELECTED / 2;
                    assertTrue(at[0] - half >= 0 && at[0] + half <= size[0], "x " + at[0] + " at " + size[0]);
                    assertTrue(at[1] - half >= 0 && at[1] + half <= layout.textTop(), "y " + at[1] + " at " + size[1]);
                }
            }
            assertTrue(layout.textTop() + HoldWheelLayout.LINES * HoldWheelLayout.LINE <= size[1] - HoldWheelLayout.VANILLA_HUD);
        }
    }

    @Test
    void neighboursDoNotTouch() {
        for (int[] size : SIZES) {
            HoldWheelLayout layout = HoldWheelLayout.of(size[0], size[1]);
            for (int n = 2; n <= 10; n++) {
                int[] a = layout.spot(0, n);
                int[] b = layout.spot(1, n);
                double apart = Math.hypot(a[0] - b[0], a[1] - b[1]);
                assertTrue(apart >= HoldWheelLayout.ICON + 4, n + " entries are " + apart + " apart at " + size[0] + "x" + size[1]);
            }
        }
    }

    @Test
    void theFirstEntryIsAtTheTopAndTheRestGoClockwise() {
        HoldWheelLayout layout = HoldWheelLayout.of(640, 360);
        int[] top = layout.spot(0, 4);
        assertEquals(320, top[0]);
        assertTrue(top[1] < layout.centreY());
        assertTrue(layout.spot(1, 4)[0] > 320);
    }

    @Test
    void theMousePicksTheEntryItPointsAt() {
        HoldWheelLayout layout = HoldWheelLayout.of(640, 360);
        for (int n = 1; n <= 10; n++) {
            for (int i = 0; i < n; i++) {
                int[] at = layout.spot(i, n);
                assertEquals(i, HoldWheelLayout.pointed(at[0] - layout.centreX(), at[1] - layout.centreY(), n));
            }
        }
        assertEquals(-1, HoldWheelLayout.pointed(3.0D, 2.0D, 5));
        assertEquals(-1, HoldWheelLayout.pointed(0.0D, 0.0D, 5));
    }
}
