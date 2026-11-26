package com.efkrdnz.magical.magic.primordial.shape;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class DeepShapeTest {
    private static final DeepShape SEA = DeepShape.of("", 60.0D, 800, 0.3D);
    private static final DeepShape STILL = DeepShape.of("still_water", 60.0D, 800, 0.3D);
    private static final DeepShape WALL = DeepShape.of("brine_wall", 80.0D, 800, 0.3D);
    private static final DeepShape UNDERTOW = DeepShape.of("undertow", 60.0D, 800, 0.3D);
    private static final MovingGround.Heights FLAT = (x, z) -> 64;

    @Test
    void theSeaRisesToItsDepthAndDrainsFromTheRimIn() {
        assertEquals(0.0D, SEA.level(0.0D), 1.0E-9);
        assertEquals(DeepShape.DEPTH, SEA.level(DeepShape.RISE_TICKS), 1.0E-9);
        assertEquals(SEA.radius(), SEA.extent(SEA.drainStart()), 1.0E-9);
        double last = SEA.extent(SEA.drainStart());
        for (int t = SEA.drainStart(); t <= SEA.length(); t += 10) {
            assertTrue(SEA.extent(t) <= last + 1.0E-9, "the waterline only goes inward");
            last = SEA.extent(t);
        }
        assertEquals(0.0D, SEA.extent(SEA.length()), 1.0E-9);
    }

    @Test
    void aBodyUnderTheSurfaceInsideTheRadiusIsInTheSea() {
        int t = DeepShape.RISE_TICKS + 40;
        assertTrue(SEA.inSea(5.0D, 2.0D, 5.0D, t));
        assertFalse(SEA.inSea(5.0D, DeepShape.DEPTH + 3.0D, 5.0D, t), "above the waves");
        assertFalse(SEA.inSea(SEA.radius() + 2.0D, 2.0D, 0.0D, t), "outside the rim");
        assertFalse(SEA.inSea(5.0D, 2.0D, 5.0D, -10.0D), "not before the law");
    }

    @Test
    void stillWaterHasNoWaveAndNoCurrent() {
        int t = DeepShape.RISE_TICKS + 40;
        assertEquals(STILL.level(t), STILL.surface(17.0D, -9.0D, t), 1.0E-9);
        assertEquals(0.0D, STILL.current(30.0D, t), 1.0E-9);
        assertNotEquals(SEA.level(t), SEA.surface(17.0D, -9.0D, t), "the plain sea rolls");
        assertTrue(SEA.current(30.0D, t) > 0.0D);
    }

    @Test
    void theDrainDueIsTheInverseOfTheWaterline() {
        for (double d = 0.5D; d < SEA.radius(); d += 1.5D) {
            int due = SEA.drainDue(d);
            assertTrue(SEA.extent(due) <= d + 1.0E-6, "the waterline has passed a column by its due tick");
            assertTrue(SEA.extent(due - 1) > d - 1.0E-6, "and not long before");
        }
    }

    @Test
    void theScourRunsFromTheRimInwardAndNeverSweepsAcross() {
        PrimordialEdits plan = DeepPlan.plan(SEA, FLAT, 0, 64, 0, 1, 2, Integer.MAX_VALUE);
        assertTrue(plan.size() > 0);
        for (int c = 0; c < plan.size(); c += 5) {
            BlockPos p = BlockPos.of(plan.cellAt(c));
            double d = Math.hypot(p.getX(), p.getZ());
            assertTrue(d <= SEA.radius() + 1.0E-9);
            int base = SEA.drainDue(d);
            assertTrue(plan.dueAt(c) >= base && plan.dueAt(c) <= base + DeepPlan.STRIP_PASSES * DeepShape.SCOUR_GAP
                    + DeepPlan.JITTER + DeepPlan.MOUND, "each cell is due when the waterline passes it, never by a side");
        }
        assertEquals(SEA.drainDue(40.0D), SEA.drainDue(Math.hypot(-40.0D, 0.0D)));
    }

    @Test
    void theHeartGetsAMoundAndNoScour() {
        PrimordialEdits plan = DeepPlan.plan(SEA, FLAT, 0, 64, 0, 1, 2, Integer.MAX_VALUE);
        int placed = 0;
        for (int c = 0; c < plan.size(); c++) {
            BlockPos p = BlockPos.of(plan.cellAt(c));
            if (Math.hypot(p.getX(), p.getZ()) < DeepShape.BASIN) {
                assertEquals(PrimordialCell.PLACE, PrimordialCell.op(plan.payloadAt(c)));
                assertTrue(p.getY() >= 64 && p.getY() < 64 + DeepPlan.MOUND);
                placed++;
            }
        }
        assertTrue(placed > 0);
        assertEquals(DeepPlan.MOUND, DeepPlan.mound(0.0D));
        assertEquals(0, DeepPlan.mound(DeepShape.BASIN));
    }

    @Test
    void theBrineWallRunsOutAndItsScourFollowsTheCrest() {
        double last = -1.0D;
        for (int t = 0; t <= DeepShape.WALL_TICKS; t += 5) {
            assertTrue(WALL.wallFront(t) > last, "the crest only runs out");
            last = WALL.wallFront(t);
        }
        assertEquals(WALL.radius(), WALL.wallFront(DeepShape.WALL_TICKS), 1.0E-9);
        for (double d = 5.0D; d < WALL.radius(); d += 3.0D) {
            int due = WALL.wallDue(d);
            assertTrue(WALL.wallFront(due) >= d - 1.0E-6 && WALL.wallFront(due - 1) < d + 1.0E-6);
        }
        PrimordialEdits plan = DeepPlan.plan(WALL, FLAT, 0, 64, 0, 1, 2, Integer.MAX_VALUE);
        for (int c = 0; c < plan.size(); c += 7) {
            BlockPos p = BlockPos.of(plan.cellAt(c));
            int base = WALL.wallDue(Math.hypot(p.getX(), p.getZ()));
            assertTrue(plan.dueAt(c) >= base && plan.dueAt(c) <= base + DeepPlan.TEAR_PASSES * 2 + DeepPlan.JITTER);
        }
        assertTrue(WALL.wallHeight(10.0D) > WALL.wallHeight(DeepShape.WALL_TICKS - 10), "the wave lowers as it spreads");
    }

    @Test
    void theWaveCarriesWhatItsFaceCatchesAndNothingAheadOfIt() {
        int t = 100;
        double front = WALL.wallFront(t);
        assertTrue(WALL.carries(front - 2.0D, 1.0D, t));
        assertFalse(WALL.carries(front + 5.0D, 1.0D, t), "ahead of the crest");
        assertFalse(WALL.carries(front - DeepShape.WALL_BACK - 4.0D, 1.0D, t), "behind its back");
        assertEquals(0.0D, WALL.water(front + 1.0D, t), 1.0E-9);
        assertTrue(WALL.water(front - 1.0D, t) > 10.0D);
    }

    @Test
    void undertowChannelsOpenFromTheHeartOutward() {
        DeepChannels channels = UNDERTOW.channels();
        int length = UNDERTOW.length();
        assertTrue(channels.channel(0, 0), "the heart is always open");
        int open = 0;
        int all = 0;
        for (int x = -60; x <= 60; x++) {
            for (int z = -60; z <= 60; z++) {
                if (Math.hypot(x + 0.5D, z + 0.5D) > 60.0D) {
                    continue;
                }
                all++;
                int due = channels.due(x, z, length);
                if (due < 0) {
                    continue;
                }
                open++;
                int base = channels.frontDue(Math.hypot(x + 0.5D, z + 0.5D), length);
                assertTrue(due >= base && due <= base + DeepChannels.WIDEN, "a channel opens as the front reaches it");
            }
        }
        double share = open / (double) all;
        assertTrue(share > 0.05D && share < 0.45D, "a labyrinth, not a lake nor nothing: " + share);
    }

    @Test
    void undertowDigsOnlyItsChannelsDownToTheFloor() {
        PrimordialEdits plan = DeepPlan.plan(UNDERTOW, FLAT, 0, 64, 0, 1, 2, Integer.MAX_VALUE);
        assertTrue(plan.size() > 0);
        for (int c = 0; c < plan.size(); c += 11) {
            BlockPos p = BlockPos.of(plan.cellAt(c));
            assertTrue(UNDERTOW.channels().channel(p.getX(), p.getZ()));
            assertTrue(p.getY() <= 63 && p.getY() >= 64 - DeepShape.CHANNEL_DEPTH);
            assertEquals(PrimordialCell.ERASE, PrimordialCell.op(plan.payloadAt(c)));
        }
    }

    @Test
    void theTeethBiteOnTheirBeatWhileTheSeaStands() {
        assertFalse(SEA.teethAt(DeepShape.RISE_TICKS - DeepShape.TEETH_EVERY));
        assertTrue(SEA.teethAt(DeepShape.RISE_TICKS));
        assertFalse(SEA.teethAt(DeepShape.RISE_TICKS + 1));
        assertFalse(SEA.teethAt(SEA.drainStart() + DeepShape.TEETH_EVERY));
        assertFalse(WALL.teethAt(80));
        assertTrue(SEA.deepest(2.0D, DeepShape.RISE_TICKS));
        assertFalse(SEA.deepest(20.0D, DeepShape.RISE_TICKS));
    }
}
