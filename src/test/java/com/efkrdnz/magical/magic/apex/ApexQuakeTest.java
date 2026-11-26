package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ApexQuakeTest {
    @Test
    void theShakeFallsOffAsTheSquareOfWhatIsLeftToTheEdge() {
        assertEquals(0.9D, ApexQuake.felt(0.9D, 0.0D, 160.0D), 1e-9);
        assertEquals(0.225D, ApexQuake.felt(0.9D, 80.0D, 160.0D), 1e-9);
        assertEquals(0.0D, ApexQuake.felt(0.9D, 160.0D, 160.0D), 1e-9);
        assertEquals(0.0D, ApexQuake.felt(0.9D, 400.0D, 160.0D), 1e-9);
    }

    @Test
    void nothingBelowTheFloorIsSent() {
        // 0.12 at 70% of the way out is 0.0108, under the floor
        assertEquals(0.0D, ApexQuake.felt(0.12D, 70.0D, 100.0D), 1e-9);
        assertEquals(0.12D * 0.36D, ApexQuake.felt(0.12D, 40.0D, 100.0D), 1e-9);
        assertEquals(0.0D, ApexQuake.felt(0.5D, 0.0D, 0.0D), 1e-9);
    }
}
