package com.efkrdnz.magical.magic.kinesis.rend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SqueezeTest {
    @Test
    void aNotchIsABlockBetweenTheSmallestAndWhatItWasRaised() {
        assertEquals(15.0F, Squeeze.next(16.0F, 16.0F, -1, 0.0D));
        assertEquals(16.0F, Squeeze.next(16.0F, 16.0F, 1, 0.0D));
        assertEquals(5.0F, Squeeze.next(5.4F, 16.0F, -1, 0.0D));
        assertEquals(12.5F, Squeeze.next(12.0F, 12.5F, 1, 0.0D), "a tuned radius is come back to");
    }

    @Test
    void theWallNeverGoesPastWhoeverStandsInsideIt() {
        for (double stands = 0.1D; stands < 15.0D; stands += 0.37D) {
            float radius = 16.0F;
            for (int i = 0; i < 20; i++) {
                radius = Squeeze.next(radius, 16.0F, -1, stands);
            }
            assertTrue(radius >= Math.min(16.0D, stands + 1.0D), "a wall at " + radius + " with its wielder at " + stands);
        }
        assertEquals(8.0F, Squeeze.next(8.0F, 16.0F, -1, 7.6D), "one that stands at the wall already is not pushed, and neither is the wall");
    }

    @Test
    void itsLawsGrowAsItDoesNotAndAtMostTwofold() {
        assertEquals(1.0F, Squeeze.density(16.0F, 16.0F));
        assertEquals(1.6F, Squeeze.density(10.0F, 16.0F), 1.0E-6F);
        assertEquals(2.0F, Squeeze.density(5.0F, 16.0F));
        assertEquals(1.0F, Squeeze.density(9.0F, 8.0F), "an old save that does not say how large it was raised");
        assertEquals(1.0F, Squeeze.density(0.0F, 16.0F));
    }
}
