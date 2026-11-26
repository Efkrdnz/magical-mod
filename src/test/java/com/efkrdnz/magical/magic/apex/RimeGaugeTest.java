package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Seven a block, four a second away, ten near heat, Frozen at 100, Exposure from 4 to at most 8. */
class RimeGaugeTest {
    private static final double EPS = 1.0E-9D;

    @Test
    void movingFeedsItAndTimeDrainsIt() {
        assertEquals(7.0D - 0.2D, RimeGauge.step(0.0D, 1.0D, false), EPS);
        assertEquals(49.8D, RimeGauge.step(50.0D, 0.0D, false), EPS);
        assertEquals(49.5D, RimeGauge.step(50.0D, 0.0D, true), EPS, "heat thaws ten a second");
        assertEquals(0.0D, RimeGauge.step(0.1D, 0.0D, false), EPS, "never under zero");
        assertEquals(100.0D, RimeGauge.step(99.0D, 3.0D, false), EPS, "never over a hundred");
        assertEquals(70.0D - 0.2D, RimeGauge.step(0.0D, 10.0D, false), EPS, "a teleport counts by its distance");
    }

    @Test
    void aBodyIsFrozenAtAHundred() {
        assertFalse(RimeGauge.frozen(99.9D));
        assertTrue(RimeGauge.frozen(100.0D));
        assertEquals(80, RimeGauge.FROZEN_TICKS);
    }

    @Test
    void theSlowIsRimeOverAHundredAndFifty() {
        assertEquals(0.5D, RimeGauge.slow(75.0D), EPS);
        assertEquals(2.0D / 3.0D, RimeGauge.slow(100.0D), EPS);
    }

    @Test
    void theOverlayNeverReachesVanillasFreeze() {
        assertEquals(69, RimeGauge.overlayTicks(50.0D));
        for (double r = 0.0D; r <= 200.0D; r += 0.5D) {
            assertTrue(RimeGauge.overlayTicks(r) < 140, "vanilla's freeze damage never starts");
        }
        assertEquals(139, RimeGauge.overlayTicks(100.0D));
    }

    @Test
    void exposureRampsAFifteenthAndCapsAtEight() {
        assertEquals(4.0D, RimeGauge.exposure(0), EPS);
        assertEquals(4.6D, RimeGauge.exposure(1), 1.0E-9D);
        assertEquals(4.0D * 1.15D * 1.15D, RimeGauge.exposure(2), EPS);
        assertEquals(8.0D, RimeGauge.exposure(5), EPS);
        assertEquals(8.0D, RimeGauge.exposure(40), EPS);
    }
}
