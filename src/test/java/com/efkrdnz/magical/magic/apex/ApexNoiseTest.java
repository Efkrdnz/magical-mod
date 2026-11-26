package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import org.junit.jupiter.api.Test;

/**
 * The noise a catastrophe's ground is cut with. The old value noise is unchanged, so every scar drawn
 * with it before is drawn the same; the strip's patches are connected rather than single pits; and
 * its gouges are long along their bearing, narrow across it, and meet themselves where the bearing wraps.
 */
class ApexNoiseTest {
    private static final long SEED = 0x5EED1234ABCDL;
    private static final int SIDE = 160;

    /** The value noise as it was written before it took a lattice point. */
    private static double oldValue(int x, int z, long seed) {
        double fx = x * ApexNoise.FREQUENCY;
        double fz = z * ApexNoise.FREQUENCY;
        int x0 = (int) Math.floor(fx);
        int z0 = (int) Math.floor(fz);
        double tx = (fx - x0) * (fx - x0) * (3.0D - 2.0D * (fx - x0));
        double tz = (fz - z0) * (fz - z0) * (3.0D - 2.0D * (fz - z0));
        double a = ApexNoise.roll(x0, 0, z0, seed);
        double b = ApexNoise.roll(x0 + 1, 0, z0, seed);
        double c = ApexNoise.roll(x0, 0, z0 + 1, seed);
        double d = ApexNoise.roll(x0 + 1, 0, z0 + 1, seed);
        double top = a + (b - a) * tx;
        double bottom = c + (d - c) * tx;
        return top + (bottom - top) * tz;
    }

    @Test
    void theOldValueNoiseIsUnchanged() {
        for (int x = -70; x <= 70; x += 7) {
            for (int z = -70; z <= 70; z += 5) {
                assertEquals(oldValue(x, z, SEED), ApexNoise.value(x, z, SEED), 0.0D, "at " + x + "," + z);
            }
        }
    }

    /** The mean size of the connected groups of cells marked true, four-neighbour. */
    private static double meanGroup(boolean[][] marked) {
        boolean[][] seen = new boolean[SIDE][SIDE];
        int groups = 0;
        int cells = 0;
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                if (!marked[x][z] || seen[x][z]) {
                    continue;
                }
                groups++;
                seen[x][z] = true;
                queue.add(new int[] {x, z});
                while (!queue.isEmpty()) {
                    int[] at = queue.poll();
                    cells++;
                    for (int[] step : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int nx = at[0] + step[0];
                        int nz = at[1] + step[1];
                        if (nx >= 0 && nz >= 0 && nx < SIDE && nz < SIDE && marked[nx][nz] && !seen[nx][nz]) {
                            seen[nx][nz] = true;
                            queue.add(new int[] {nx, nz});
                        }
                    }
                }
            }
        }
        return groups == 0 ? 0.0D : cells / (double) groups;
    }

    @Test
    void theStripsPatchesAreConnectedGroundNotSinglePits() {
        boolean[][] blob = new boolean[SIDE][SIDE];
        boolean[][] pits = new boolean[SIDE][SIDE];
        int covered = 0;
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                blob[x][z] = ApexNoise.blob(x, z, SEED) < 0.35D;
                pits[x][z] = ApexNoise.roll(x, 0, z, SEED) < 0.2D;
                covered += blob[x][z] ? 1 : 0;
                double v = ApexNoise.blob(x, z, SEED);
                assertTrue(v >= 0.0D && v <= 1.0D);
            }
        }
        double share = covered / (double) (SIDE * SIDE);
        assertTrue(share > 0.05D && share < 0.5D, "the threshold must cut a fair share of the ground: " + share);
        double patches = meanGroup(blob);
        double scattered = meanGroup(pits);
        assertTrue(patches >= 20.0D, "a patch must be a stretch of ground, mean " + patches);
        assertTrue(patches >= 10.0D * scattered, "patches " + patches + " against pits " + scattered);
    }

    @Test
    void aGougeIsLongAlongItsBearingAndNarrowAcrossIt() {
        double along = 0.0D;
        double across = 0.0D;
        int n = 0;
        for (int k = 0; k < 360; k += 3) {
            double bearing = Math.toRadians(k);
            for (int r = 30; r <= 80; r += 5) {
                int x = (int) Math.round(Math.cos(bearing) * r);
                int z = (int) Math.round(Math.sin(bearing) * r);
                int outX = (int) Math.round(Math.cos(bearing) * (r + 2));
                int outZ = (int) Math.round(Math.sin(bearing) * (r + 2));
                int sideX = (int) Math.round(x - Math.sin(bearing) * 2.0D);
                int sideZ = (int) Math.round(z + Math.cos(bearing) * 2.0D);
                double here = ApexNoise.streak(x, z, SEED, EventHorizon.GOUGE_CELLS, EventHorizon.GOUGE_LENGTH);
                along += Math.abs(here - ApexNoise.streak(outX, outZ, SEED, EventHorizon.GOUGE_CELLS, EventHorizon.GOUGE_LENGTH));
                across += Math.abs(here - ApexNoise.streak(sideX, sideZ, SEED, EventHorizon.GOUGE_CELLS, EventHorizon.GOUGE_LENGTH));
                n++;
            }
        }
        assertTrue(along * 2.0D < across, "two blocks out must change the streak far less than two blocks aside: "
                + along / n + " against " + across / n);
    }

    @Test
    void aGougeMeetsItselfWhereTheBearingWraps() {
        for (int r = 200; r <= 900; r += 100) {
            double above = ApexNoise.streak(-r, 1, SEED, EventHorizon.GOUGE_CELLS, EventHorizon.GOUGE_LENGTH);
            double below = ApexNoise.streak(-r, -1, SEED, EventHorizon.GOUGE_CELLS, EventHorizon.GOUGE_LENGTH);
            assertTrue(Math.abs(above - below) < 0.15D, "a seam at the west, " + r + " out: " + above + " against " + below);
        }
    }
}
