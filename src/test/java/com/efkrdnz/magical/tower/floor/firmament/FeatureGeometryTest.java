package com.efkrdnz.magical.tower.floor.firmament;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The shards, tethers, upfalls and the rift's throw, each against a case worked by hand. */
class FeatureGeometryTest {
    private static final FirmamentTerrain TERRAIN = FirmamentTerrain.WORLD;

    @Test
    void anUprightShardSpansItsWholeLengthAtItsMiddle() {
        Shards.Shard shard = Shards.shard(1, 0, 300, 0, 0.0, 0.0, 200, 40, 8);
        double[] span = Shards.span(shard, 0.5, 0.5, 200, 40, 8);
        assertNotNull(span);
        assertEquals(-200, span[0], 1e-6);
        assertEquals(200, span[1], 1e-6);
        assertNull(Shards.span(shard, 0.5, 50, 200, 40, 8), "beyond its width");
        assertNull(Shards.span(shard, 20, 0.5, 200, 40, 8), "beyond its thickness");
    }

    @Test
    void aLeaningShardCrossesItsCentreAndRisesAlongItsLean() {
        Shards.Shard shard = Shards.shard(2, 0, 300, 0, Math.toRadians(45), 0.0, 200, 40, 8);
        double[] middle = Shards.span(shard, 0, 0, 200, 40, 8);
        assertNotNull(middle);
        assertTrue(middle[0] < 0 && middle[1] > 0);
        double[] along = Shards.span(shard, 100, 0, 200, 40, 8);
        assertNotNull(along);
        assertTrue(along[0] > middle[0], "leaning toward +x, it stands higher there");
    }

    @Test
    void aTetherCrossesItsGapAndASnappedOneEndsAtItsBreak() {
        Tethers tethers = new Tethers(Firmament.SEED, new Noise(Firmament.SEED), TERRAIN.tear(), TERRAIN.fragments(), TERRAIN);
        Tethers.Tether whole = new Tethers.Tether(1, 0, 400, 0, 100, 400, 0, 400, 0, 1, 0, false, 4, 1.6, 0, 0);
        Column column = new Column();
        tethers.column(whole, 50, 0, column);
        assertTrue(column.get(400).solid(), "the span's middle");
        column.reset();
        tethers.column(whole, 50, 10, column);
        assertEquals(Integer.MAX_VALUE, column.lowest(), "beside the span");
        Tethers.Tether snapped = new Tethers.Tether(2, 0, 400, 0, 100, 400, 0, 400, 0, 0.5, 1, false, 4, 1.6, 0, 0);
        column.reset();
        tethers.column(snapped, 70, 0, column);
        assertEquals(Integer.MAX_VALUE, column.lowest(), "past the break");
        column.reset();
        tethers.column(snapped, 49, 0, column);
        assertEquals(Mat.RIFT_CRYSTAL, column.get(400), "a crystal at the break");
    }

    @Test
    void everyUpfallRisesFromItsRiverAndTheRiverHoldsWater() {
        List<Rivers.River> rivers = new ArrayList<>();
        for (int i = -10; i <= 10; i++) {
            for (int j = -10; j <= 10; j++) {
                rivers.addAll(TERRAIN.rivers().of(i, j));
            }
        }
        assertTrue(rivers.size() >= 10, "rivers found: " + rivers.size());
        for (Rivers.River river : rivers) {
            int x = (int) Math.floor(river.upfallX());
            int z = (int) Math.floor(river.upfallZ());
            Column column = new Column();
            TERRAIN.column(x, z, column);
            assertEquals(Mat.UPFALL, column.get(river.level()), "upfall at its river's level, " + x + "," + z);
            assertTrue(column.get(river.level() - 3).solid(), "the river bed under the upfall");
            assertTrue(river.upfallTop() > river.level() + 100 && river.upfallTop() <= Firmament.UPFALL_CEILING);
            int mx = (int) Math.floor(river.xs()[4]);
            int mz = (int) Math.floor(river.zs()[4]);
            column.reset();
            TERRAIN.column(mx, mz, column);
            Mat surface = column.get(river.level());
            assertTrue(surface == Mat.WATER || surface == Mat.UPFALL, "water along the course at " + mx + "," + mz + ": " + surface);
        }
    }

    @Test
    void theSeaThrowsAFallenPlayerOntoFirmGround() {
        Tear tear = TERRAIN.tear();
        int x = (int) (tear.riftX + tear.axisX() * 500);
        int z = (int) (tear.riftZ + tear.axisZ() * 500);
        assertNull(TERRAIN.land(x, z), "the fall is over the open chasm");
        int[] at = RiftReturn.landing(TERRAIN, x, z);
        FirmamentTerrain.Land land = TERRAIN.land(at[0], at[2]);
        assertNotNull(land);
        assertTrue(land.ground().edge() > RiftReturn.FIRM);
        Column column = new Column();
        TERRAIN.column(at[0], at[2], column);
        assertTrue(column.get(at[1] - 1).solid(), "it stands on something");
    }
}
