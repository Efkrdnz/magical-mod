package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.apex.ApexDecay.Ground;
import com.efkrdnz.magical.magic.apex.ApexDecay.Kind;
import com.efkrdnz.magical.magic.apex.ApexDecay.Outcome;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ApexDecayTest {
    @Test
    void eachKindTakesOneStepDownItsChain() {
        assertEquals(Outcome.COBBLE, ApexDecay.age(Kind.STONE));
        assertEquals(Outcome.GRAVEL, ApexDecay.age(Kind.COBBLE));
        assertEquals(Outcome.SAND, ApexDecay.age(Kind.GRAVEL));
        assertEquals(Outcome.BASE_STONE, ApexDecay.age(Kind.POLISHED));
        assertEquals(Outcome.CRACKED, ApexDecay.age(Kind.MASONRY));
        assertEquals(Outcome.COBBLE, ApexDecay.age(Kind.CRACKED_MASONRY));
        assertEquals(Outcome.SAND, ApexDecay.age(Kind.SANDSTONE));
        assertEquals(Outcome.DIRT, ApexDecay.age(Kind.GRASS));
        assertEquals(Outcome.COARSE_DIRT, ApexDecay.age(Kind.DIRT));
        assertEquals(Outcome.SAND, ApexDecay.age(Kind.COARSE));
        assertEquals(Outcome.STRIPPED, ApexDecay.age(Kind.LOG));
        assertEquals(Outcome.NEXT_COPPER, ApexDecay.age(Kind.COPPER));
        assertEquals(Outcome.NEXT_ANVIL, ApexDecay.age(Kind.ANVIL));
        for (Kind still : Set.of(Kind.SAND, Kind.STRIPPED_LOG, Kind.DEAD, Kind.FLUID, Kind.OTHER)) {
            assertEquals(Outcome.NONE, ApexDecay.age(still), still.name());
        }
    }

    @Test
    void onlyVegetationWithers() {
        Set<Kind> withering = EnumSet.of(Kind.LEAVES, Kind.PLANT, Kind.CROP, Kind.SNOW_LAYER);
        for (Kind kind : Kind.values()) {
            assertEquals(withering.contains(kind), ApexDecay.age(kind) == Outcome.WITHER, kind.name());
            if (ApexDecay.age(kind) == Outcome.WITHER) {
                assertTrue(ApexDecay.vegetation(kind), kind.name());
            }
        }
    }

    @Test
    void everyGroundKindReachesDustWithinFourSteps() {
        for (Kind kind : EnumSet.of(Kind.STONE, Kind.POLISHED, Kind.MASONRY, Kind.CRACKED_MASONRY, Kind.COBBLE,
                Kind.GRAVEL, Kind.SANDSTONE, Kind.GRASS, Kind.DIRT, Kind.COARSE, Kind.SAND)) {
            Kind at = kind;
            int steps = 0;
            while (!ApexDecay.chainEnd(at) && steps < 10) {
                at = ApexDecay.after(ApexDecay.age(at), at);
                steps++;
            }
            assertTrue(ApexDecay.chainEnd(at), kind + " never reached dust");
            assertTrue(steps <= 4, kind + " took " + steps);
            assertFalse(ApexDecay.vegetation(kind), kind + " is ground");
        }
    }

    @Test
    void looseMatterOverAHollowSettlesInsteadOfFalling() {
        assertEquals(Outcome.COARSE_DIRT, ApexDecay.settle(Outcome.GRAVEL, true));
        assertEquals(Outcome.COARSE_DIRT, ApexDecay.settle(Outcome.SAND, true));
        assertEquals(Outcome.GRAVEL, ApexDecay.settle(Outcome.GRAVEL, false));
        assertEquals(Outcome.COBBLE, ApexDecay.settle(Outcome.COBBLE, true));
    }

    @Test
    void aWalkPacksIntoOneInt() {
        for (Ground ground : Ground.values()) {
            for (int edits : new int[] {0, 1, 4, 13, 1000}) {
                int packed = ApexDecay.pack(edits, ground);
                assertEquals(edits, ApexDecay.edits(packed));
                assertEquals(ground, ApexDecay.ground(packed));
            }
        }
    }
}
