package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.apex.ApexHeat.Outcome;
import org.junit.jupiter.api.Test;

class ApexHeatTest {
    @Test
    void eachKindWaitsForItsThreshold() {
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.SAND, 0.34D, 0.0D, 0.0D));
        assertEquals(Outcome.GLASS, ApexHeat.burn(ApexGround.SAND, 0.35D, 0.0D, 0.0D));
        assertEquals(Outcome.DIRT, ApexHeat.burn(ApexGround.GRASS, 0.10D, 0.0D, 0.0D));
        assertEquals(Outcome.COARSE_DIRT, ApexHeat.burn(ApexGround.GRASS, 0.45D, 0.0D, 0.0D));
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.DIRT, 0.44D, 0.0D, 0.0D));
        assertEquals(Outcome.COARSE_DIRT, ApexHeat.burn(ApexGround.DIRT, 0.45D, 0.0D, 0.0D));
        assertEquals(Outcome.MAGMA, ApexHeat.burn(ApexGround.STONE, 0.75D, 0.0D, 0.0D));
        assertEquals(Outcome.TERRACOTTA, ApexHeat.burn(ApexGround.CLAY, 0.5D, 0.0D, 0.0D));
        assertEquals(Outcome.AIR, ApexHeat.burn(ApexGround.SNOW, 0.01D, 0.0D, 0.0D));
        assertEquals(Outcome.MELT, ApexHeat.burn(ApexGround.ICE, 0.01D, 0.0D, 0.0D));
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.PACKED_ICE, 0.39D, 0.0D, 0.0D));
        assertEquals(Outcome.EVAPORATE, ApexHeat.burn(ApexGround.WATER, 0.3D, 0.0D, 0.0D));
        assertEquals(Outcome.BURN_AWAY, ApexHeat.burn(ApexGround.LEAVES, 0.15D, 0.0D, 0.0D));
        assertEquals(Outcome.STRIPPED, ApexHeat.burn(ApexGround.LOG, 0.3D, 0.0D, 0.0D));
        assertEquals(Outcome.AIR, ApexHeat.burn(ApexGround.PLANT, 0.05D, 0.0D, 0.0D));
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.OTHER, 1.0D, 0.0D, 0.0D));
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.LAVA, 1.0D, 0.0D, 0.0D));
    }

    @Test
    void theRollIsTheHeatTimesTheWeight() {
        assertEquals(Outcome.GLASS, ApexHeat.burn(ApexGround.SAND, 0.6D, 0.59D, 0.0D));
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.SAND, 0.6D, 0.61D, 0.0D));
        // magma at 0.7 of the heat, a log to ash at half
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.STONE, 1.0D, 0.71D, 0.0D));
        assertEquals(Outcome.MAGMA, ApexHeat.burn(ApexGround.STONE, 1.0D, 0.69D, 0.0D));
        assertEquals(Outcome.BURN_AWAY, ApexHeat.burn(ApexGround.LOG, 0.9D, 0.44D, 0.0D));
        assertEquals(Outcome.STRIPPED, ApexHeat.burn(ApexGround.LOG, 0.9D, 0.46D, 0.0D));
        assertEquals(Outcome.BURN_AWAY, ApexHeat.burn(ApexGround.STRIPPED_LOG, 0.9D, 0.44D, 0.0D));
    }

    @Test
    void aCertaintyScorchesGrassBelowItsThreshold() {
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.GRASS, 0.05D, 0.5D, 0.0D));
        assertEquals(Outcome.DIRT, ApexHeat.burn(ApexGround.GRASS, 0.05D, 0.5D, 0.97D));
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.GRASS, 0.05D, 0.98D, 0.97D));
        // and only grass and plants: sand still waits for its heat
        assertEquals(Outcome.NONE, ApexHeat.burn(ApexGround.SAND, 0.05D, 0.0D, 0.97D));
    }

    @Test
    void theNoiseIsPatchyDeterministicAndBounded() {
        double low = 1.0D;
        double high = 0.0D;
        for (int x = -200; x < 200; x += 3) for (int z = -200; z < 200; z += 7) {
            double v = ApexNoise.value(x, z, 42L);
            assertTrue(v >= 0.0D && v <= 1.0D);
            low = Math.min(low, v);
            high = Math.max(high, v);
            double p = ApexNoise.patchy(0.5D, x, z, 42L);
            assertTrue(p >= 0.275D - 1e-9 && p <= 0.725D + 1e-9);
        }
        assertTrue(high - low > 0.6D, "the noise barely moves: " + low + ".." + high);
        assertEquals(ApexNoise.roll(3, 70, -9, 7L), ApexNoise.roll(3, 70, -9, 7L));
        assertNotEquals(ApexNoise.roll(3, 70, -9, 7L), ApexNoise.roll(3, 70, -9, 8L));
        double sum = 0.0D;
        for (int i = 0; i < 10000; i++) sum += ApexNoise.roll(i, 64, -i, 1L);
        assertEquals(0.5D, sum / 10000.0D, 0.02D);
    }
}
