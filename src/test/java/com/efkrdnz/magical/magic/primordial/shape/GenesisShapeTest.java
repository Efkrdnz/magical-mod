package com.efkrdnz.magical.magic.primordial.shape;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class GenesisShapeTest {
    private static final GenesisShape MOUNTAIN = GenesisShape.of("", 80.0D, 150.0D, 800, 0.7D);
    private static final GenesisShape SPIRE = GenesisShape.of("spire", 48.0D, 300.0D, 600, 0.7D);
    private static final MovingGround.Heights FLAT = (x, z) -> 65;

    @Test
    void theMountainPeaksAtTheMiddleAndEndsAtItsFoot() {
        for (GenesisShape shape : new GenesisShape[] {MOUNTAIN, SPIRE}) {
            assertEquals(shape.peak(), shape.height(0.0D, 0.0D), shape.peak() * 0.05D, "the middle is the peak");
            double extent = shape.extent();
            for (double a = 0.0D; a < Math.PI * 2.0D; a += 0.1D) {
                assertEquals(0.0D, shape.height(Math.cos(a) * extent, Math.sin(a) * extent), 1.0E-9, "nothing past the foot");
            }
            for (double x = -extent; x <= extent; x += 1.0D) {
                for (double z = -extent; z <= extent; z += 1.0D) {
                    double h = shape.height(x, z);
                    assertTrue(h >= 0.0D && h <= shape.peak() + 1.0E-9, "bounded by the peak");
                }
            }
        }
    }

    @Test
    void theMountainHasNoCliffsOfNoise() {
        double extent = MOUNTAIN.extent();
        double worst = 0.0D;
        for (double x = -extent; x < extent; x += 1.0D) {
            for (double z = -extent; z < extent; z += 1.0D) {
                double h = MOUNTAIN.height(x, z);
                worst = Math.max(worst, Math.abs(MOUNTAIN.height(x + 1.0D, z) - h));
                worst = Math.max(worst, Math.abs(MOUNTAIN.height(x, z + 1.0D) - h));
            }
        }
        assertTrue(worst < MOUNTAIN.peak() * 0.12D, "steepest step " + worst);
    }

    @Test
    void everyColumnRisesAtOnceAndNoBlockIsLaidAboveTheSurface() {
        for (int n : new int[] {1, 2, 7, 40, 90}) {
            int previous = 0;
            for (int k = 0; k < n; k++) {
                int due = MOUNTAIN.due(k, n);
                assertTrue(due >= previous, "a higher block is never laid before a lower one");
                assertTrue(due <= MOUNTAIN.rise(), "and every block is laid by the end of the rise");
                assertTrue(MOUNTAIN.surface(0, n, due) >= k + 1 - 1.0E-6, "the surface is over block " + k + " of " + n + " when it is laid");
                previous = due;
            }
        }
        assertEquals(0.0D, MOUNTAIN.grown(0.0D), 1.0E-9);
        assertEquals(1.0D, MOUNTAIN.grown(MOUNTAIN.rise()), 1.0E-9);
        assertTrue(MOUNTAIN.grown(MOUNTAIN.rise() * 0.25D) > 0.25D, "fast early");
    }

    @Test
    void theRockIsLaidInBandsDarkBelowAndSnowAbove() {
        int oy = 64;
        int foot = MOUNTAIN.stratum(0, oy + 2, 0, oy);
        assertTrue(foot == GenesisShape.DEEPSLATE || foot == GenesisShape.COBBLED_DEEPSLATE, "deepslate at the foot");
        assertEquals(GenesisShape.SNOW, MOUNTAIN.stratum(0, oy + 148, 0, oy), "snow on the peak");
        assertEquals(GenesisShape.OBSIDIAN, SPIRE.stratum(0, oy + 299, 0, oy), "the Spire's tip is obsidian");
    }

    @Test
    void theValleyFillsAndTheFootFollowsTheGround() {
        assertEquals(64 + Math.round(MOUNTAIN.height(0, 0)), MOUNTAIN.target(50, 64, 0, 0), 1, "the middle stands on the aim's height");
        double foot = MOUNTAIN.foot(0.0D);
        assertEquals(50, MOUNTAIN.target(50, 64, foot + 1.0D, 0.0D), "past the foot nothing rises");
    }

    @Test
    void thePlanRisesFromTheBottomAndRegrowsOnlyAfterTheRise() {
        PrimordialEdits plan = MOUNTAIN.plan(FLAT, FLAT, 0, 65, 0, 3_000_000);
        assertTrue(plan.size() > 500_000, "a mountain is a lot of rock: " + plan.size());
        Map<Long, Integer> lastRock = new HashMap<>();
        int regrown = 0;
        for (int i = 0; i < plan.size(); i++) {
            long cell = plan.cellAt(i);
            int code = PrimordialCell.arg(plan.payloadAt(i));
            assertEquals(PrimordialCell.CUSTOM, PrimordialCell.op(plan.payloadAt(i)));
            long column = BlockPos.asLong(BlockPos.getX(cell), 0, BlockPos.getZ(cell));
            if (code <= GenesisShape.BLACKSTONE) {
                Integer below = lastRock.put(column, BlockPos.getY(cell));
                assertTrue(below == null || below < BlockPos.getY(cell), "a column is laid bottom up");
                assertTrue(plan.dueAt(i) <= MOUNTAIN.rise());
            } else if (code == GenesisShape.GRASS || code == GenesisShape.MOSS) {
                regrown++;
                assertTrue(plan.dueAt(i) >= MOUNTAIN.rise(), "the slopes turn green only once risen");
            }
        }
        assertTrue(regrown > 500, "the gentle slopes regrow: " + regrown);
        for (int i = 1; i < plan.size(); i++) {
            assertTrue(plan.dueAt(i) >= plan.dueAt(i - 1), "the plan is in time order");
        }
    }

    @Test
    void theContourRunsDownFromThePeak() {
        assertTrue(Double.isNaN(MOUNTAIN.contour(MOUNTAIN.rise() - 1)));
        assertEquals(1.0D, MOUNTAIN.contour(MOUNTAIN.rise()), 1.0E-9);
        assertEquals(0.0D, MOUNTAIN.contour(MOUNTAIN.rise() + GenesisShape.REGROW_TICKS), 1.0E-9);
        assertTrue(MOUNTAIN.regrowAt(0.8D) < MOUNTAIN.regrowAt(0.2D), "the high slopes green first");
        assertTrue(Double.isNaN(SPIRE.contour(SPIRE.rise())), "the Spire never greens");
    }

    @Test
    void islandsNeverOverlapAndEachHasGround() {
        GenesisIslands islands = GenesisIslands.of(90.0D, 0.7D);
        assertTrue(islands.pieces() >= 30, "an archipelago: " + islands.pieces());
        int[] seen = new int[islands.pieces()];
        double extent = islands.extent();
        for (double x = -extent; x <= extent; x += 0.5D) {
            for (double z = -extent; z <= extent; z += 0.5D) {
                int p = islands.pieceAt(x, z);
                if (p >= 0) {
                    seen[p]++;
                    assertTrue(Math.hypot(x - islands.centreX(p), z - islands.centreZ(p)) <= islands.pieceReach());
                }
            }
        }
        for (int count : seen) {
            assertTrue(count > 60, "every island has ground");
        }
    }

    @Test
    void anIslandRisesBobsAndIsWrittenExactlyWhereItHangs() {
        GenesisIslands islands = GenesisIslands.of(40.0D, 0.7D);
        for (int p = 0; p < islands.pieces(); p++) {
            assertEquals(0.0D, islands.dy(p, islands.liftAt(p)), 1.0E-9);
            assertEquals(islands.landing(p), islands.dy(p, islands.landAt(p)), 1.0E-9);
            assertEquals(0.0D, islands.tiltX(p, islands.landAt(p)), 1.0E-9, "level when it is written");
            double previous = islands.lift(p, 2.0D, 2.0D, islands.liftAt(p));
            for (double t = islands.liftAt(p); t <= islands.landAt(p) + 5; t += 0.05D) {
                double now = islands.lift(p, 2.0D, 2.0D, t);
                assertTrue(Math.abs(now - previous) < 0.2D, "no jump at t=" + t);
                previous = now;
            }
        }
    }

    @Test
    void everyIslandBlockTakenUpIsWrittenInTheSkyLater() {
        GenesisIslands islands = GenesisIslands.of(40.0D, 0.7D);
        PrimordialEdits plan = islands.plan(FLAT, 0, 65, 0, 2_000_000);
        Map<Long, Integer> lifts = new HashMap<>();
        Map<Long, int[]> drops = new HashMap<>();
        for (int i = 0; i < plan.size(); i++) {
            int arg = PrimordialCell.arg(plan.payloadAt(i));
            if (MovingGround.what(arg) == MovingGround.LIFT) {
                assertNull(lifts.put(plan.cellAt(i), plan.dueAt(i)), "taken up once");
            } else {
                assertNull(drops.put(plan.cellAt(i), new int[] {plan.dueAt(i), MovingGround.pieceOf(arg)}), "written once");
            }
        }
        assertFalse(lifts.isEmpty());
        assertEquals(lifts.size(), drops.size());
        for (Map.Entry<Long, int[]> drop : drops.entrySet()) {
            long cell = drop.getKey();
            long from = BlockPos.asLong(BlockPos.getX(cell), BlockPos.getY(cell) - islands.landing(drop.getValue()[1]), BlockPos.getZ(cell));
            Integer up = lifts.get(from);
            assertNotNull(up, "what is written in the sky was taken from under it");
            assertTrue(drop.getValue()[0] > up, "after it went up");
        }
    }

    @Test
    void theGroveSpacesItsTreesAndGrowsThemTogether() {
        GenesisGrove grove = GenesisGrove.of(110.0D, 700, 0.7D);
        assertTrue(grove.trees() >= 40, "a forest: " + grove.trees());
        for (int i = 0; i < grove.trees(); i++) {
            for (int j = i + 1; j < grove.trees(); j++) {
                assertTrue(Math.hypot(grove.treeX(i) - grove.treeX(j), grove.treeZ(i) - grove.treeZ(j)) >= 11.0D, "trees stand apart");
            }
        }
        PrimordialEdits plan = grove.plan(FLAT, 0, 0, 2_000_000);
        int trunks = 0;
        for (int i = 0; i < plan.size(); i++) {
            if (PrimordialCell.arg(plan.payloadAt(i)) == GenesisGrove.TRUNK) {
                trunks++;
                assertTrue(plan.dueAt(i) <= grove.length() * GenesisGrove.TRUNK_SHARE + 1, "trunks are grown by their share of the law");
            }
        }
        assertTrue(trunks >= grove.trees() * 9 * 18, "three-wide trunks at least eighteen tall");
        assertFalse(grove.underCrown(grove.treeX(0), grove.treeZ(0), 0.0D), "no crown before it opens");
        assertTrue(grove.underCrown(grove.treeX(0), grove.treeZ(0), grove.length()), "under a crown once open");
    }

    @Test
    void theWorldTreeStandsAloneAtTheMiddleAndTowersOverTheForest() {
        GenesisGrove grove = GenesisGrove.of(110.0D, 700, 0.7D);
        for (int i = 0; i < grove.trees(); i++) {
            assertTrue(Math.hypot(grove.treeX(i), grove.treeZ(i)) >= GenesisGrove.CLEARING - 1.0D, "a clearing round the world tree");
            assertTrue(grove.giantHeight() > grove.treeHeight(i) * 2, "it dwarfs every other tree");
        }
        PrimordialEdits plan = grove.plan(FLAT, 0, 0, 2_000_000);
        int top = 0;
        int foot = 0;
        for (int i = 0; i < plan.size(); i++) {
            long cell = plan.cellAt(i);
            if (PrimordialCell.arg(plan.payloadAt(i)) != GenesisGrove.GIANT_WOOD || Math.hypot(BlockPos.getX(cell), BlockPos.getZ(cell)) > 4.0D) {
                continue;
            }
            top = Math.max(top, BlockPos.getY(cell));
            if (BlockPos.getY(cell) == 65) {
                foot++;
            }
        }
        assertTrue(top >= 65 + grove.giantHeight() - 1, "the trunk reaches its height: " + top);
        assertTrue(foot >= 45, "a trunk many blocks across at its foot: " + foot);
        assertTrue(grove.underCrown(12.0D, 0.0D, grove.length()), "under the world tree's crown");
    }
}
