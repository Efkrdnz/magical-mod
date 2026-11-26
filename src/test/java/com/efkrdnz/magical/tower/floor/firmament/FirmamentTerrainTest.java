package com.efkrdnz.magical.tower.floor.firmament;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FirmamentTerrainTest {
    private static final FirmamentTerrain TERRAIN = FirmamentTerrain.WORLD;

    @Test
    void everySaveGetsTheSameColumns() {
        FirmamentTerrain other = new FirmamentTerrain(Firmament.SEED);
        int[][] points = {{0, 0}, {1234, -567}, {-2600, 300}, {3800, 2900}, {(int) TERRAIN.tear().riftX, (int) TERRAIN.tear().riftZ}};
        for (int[] p : points) {
            Column a = new Column();
            Column b = new Column();
            TERRAIN.column(p[0], p[1], a);
            other.column(p[0], p[1], b);
            assertEquals(a.highest(), b.highest());
            for (int y = Firmament.MIN_Y; y <= Firmament.MAX_Y; y++) {
                assertEquals(a.get(y), b.get(y), "at " + p[0] + "," + y + "," + p[1]);
            }
        }
    }

    @Test
    void theArrivalStandsOnWholeLevelLand() {
        FirmamentTerrain.Land spawn = TERRAIN.land(0, 0);
        assertNotNull(spawn);
        assertTrue(Math.abs(spawn.top() - Firmament.BASE) < 120, "the arrival is near the plateau's height");
        assertTrue(spawn.top() - spawn.bottom() > 250, "the plateau is deep");
        for (int x = -150; x <= 150; x += 10) {
            for (int z = -150; z <= 150; z += 10) {
                assertNotNull(TERRAIN.land(x, z), "no gap near the arrival at " + x + "," + z);
            }
        }
    }

    @Test
    void breakageRisesFromTheArrivalToTheRift() {
        Tear tear = TERRAIN.tear();
        assertEquals(0.0, tear.breakage(0, 0));
        assertEquals(1.0, tear.breakage(tear.riftX, tear.riftZ), 1e-9);
        assertTrue(tear.breakage(tear.axisX() * 1500, tear.axisZ() * 1500) > tear.breakage(tear.axisX() * 400, tear.axisZ() * 400));
    }

    @Test
    void theTornLandsAreIslandsOverTheSea() {
        int land = 0;
        int open = 0;
        for (int k = 0; k < 720; k++) {
            double a = Math.toRadians(k * 0.5);
            if (TERRAIN.land((int) (Math.cos(a) * 2600), (int) (Math.sin(a) * 2600)) == null) {
                open++;
            } else {
                land++;
            }
        }
        assertTrue(open > 100, "gaps between the islands: " + open);
        assertTrue(land > 100, "islands: " + land);
    }

    @Test
    void theRiftIsOpenToTheSea() {
        Tear tear = TERRAIN.tear();
        for (double u = 400; u <= Tear.RIFT_LONG * 0.6; u += 25) {
            for (int side = -1; side <= 1; side += 2) {
                double x = tear.riftX + tear.axisX() * u * side;
                double z = tear.riftZ + tear.axisZ() * u * side;
                assertNull(TERRAIN.land((int) x, (int) z), "the chasm is open at " + (int) x + "," + (int) z);
            }
        }
    }

    @Test
    void theRimIsWholeLandFallingAlmostToTheSea() {
        Tear tear = TERRAIN.tear();
        double vx = -tear.axisZ();
        double vz = tear.axisX();
        int found = 0;
        StringBuilder seen = new StringBuilder();
        for (double d = Tear.RIFT_SHORT * 1.15; d < Tear.RIFT_SHORT * 1.5; d += 10) {
            int x = (int) (tear.riftX + vx * d);
            int z = (int) (tear.riftZ + vz * d);
            FirmamentTerrain.Land land = TERRAIN.land(x, z);
            seen.append(String.format(" [%.2f %s]", tear.riftDistance(x, z), land == null ? "-" : land.top() + "/" + land.bottom()));
            if (land != null && land.bottom() < 120) {
                found++;
            }
        }
        assertTrue(found > 10, "deep rim walls: " + found + seen);
    }

    @Test
    void theSeaOfLightLiesUnderEverythingAndNoLandTouchesIt() {
        Tear tear = TERRAIN.tear();
        int sea = 0;
        int sampled = 0;
        for (int x = -3000; x <= 6000; x += 97) {
            for (int z = -3000; z <= 6000; z += 89) {
                FirmamentTerrain.Land land = TERRAIN.land(x, z);
                if (land != null) {
                    assertTrue(land.bottom() >= Firmament.LOWEST_LAND, "land above the sea at " + x + "," + z);
                }
                if (Math.hypot(tear.along(x, z) / 300.0, tear.across(x, z) / 120.0) > 1.05) {
                    // Only a shard standing in it can take the sea's place.
                    Column column = new Column();
                    TERRAIN.column(x, z, column);
                    sampled++;
                    if (column.get(Firmament.SEA_TOP) == Mat.RIFT_LIGHT) {
                        sea++;
                    }
                }
            }
        }
        assertTrue(sea > sampled * 0.95, "sea in " + sea + " of " + sampled);
    }

    @Test
    void theZonesGoFromWholeToTorn() {
        Tear tear = TERRAIN.tear();
        assertEquals(Zone.PLATEAU, TERRAIN.zone(0, 600, 0));
        assertEquals(Zone.ABYSS, TERRAIN.zone(0, 100, 0));
        assertEquals(Zone.RIFT, TERRAIN.zone((int) tear.riftX, 600, (int) tear.riftZ));
    }

    @Test
    void aChunkIsQuickToWork_out() {
        List<int[]> chunks = new ArrayList<>();
        for (int k = 0; k < 24; k++) {
            chunks.add(new int[] {-1400 + k * 160, 900 - k * 96});
        }
        Column column = new Column();
        fill(chunks.subList(0, 4), column);
        long start = System.nanoTime();
        fill(chunks, column);
        double perChunk = (System.nanoTime() - start) / 1e6 / chunks.size();
        assertTrue(perChunk < 60.0, "a chunk took " + perChunk + " ms");
    }

    private static void fill(List<int[]> chunks, Column column) {
        for (int[] chunk : chunks) {
            FirmamentTerrain.Features features = TERRAIN.features(chunk[0], chunk[1]);
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    column.reset();
                    TERRAIN.column((chunk[0] & ~15) + dx, (chunk[1] & ~15) + dz, features, column);
                }
            }
        }
    }
}
