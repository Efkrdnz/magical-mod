package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.efkrdnz.magical.magic.apex.ApexFrost.Outcome;
import org.junit.jupiter.api.Test;

class ApexFrostTest {
    @Test
    void coldFreezesWaterSnowsGroundAndKillsPlantsPastHalf() {
        assertEquals(Outcome.ICE, ApexFrost.chill(ApexGround.WATER, 0.2D, 0.1D));
        assertEquals(Outcome.SNOW_ON_TOP, ApexFrost.chill(ApexGround.GRASS, 0.2D, 0.1D));
        assertEquals(Outcome.SNOW_ON_TOP, ApexFrost.chill(ApexGround.LEAVES, 0.2D, 0.1D));
        assertEquals(Outcome.NONE, ApexFrost.chill(ApexGround.PLANT, 0.49D, 0.0D));
        assertEquals(Outcome.AIR, ApexFrost.chill(ApexGround.PLANT, 0.5D, 0.0D));
        assertEquals(Outcome.NONE, ApexFrost.chill(ApexGround.SNOW, 1.0D, 0.0D));
        assertEquals(Outcome.NONE, ApexFrost.chill(ApexGround.GRASS, 0.0D, 0.0D));
    }

    @Test
    void lavaSetsOnlyDeepInTheColdAndOnlyOnAThirdOfRolls() {
        assertEquals(Outcome.NONE, ApexFrost.chill(ApexGround.LAVA, 0.69D, 0.0D));
        assertEquals(Outcome.OBSIDIAN, ApexFrost.chill(ApexGround.LAVA, 0.7D, 0.29D));
        assertEquals(Outcome.NONE, ApexFrost.chill(ApexGround.LAVA, 1.0D, 0.31D));
    }
}
