package com.efkrdnz.magical.magic.primordial.shape;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class SunderShapeTest {
    private static final double YAW = 0.7D;
    private static final SunderShape LINE = SunderShape.of("", 24.0D, 600, YAW);
    private static final SunderShape RING = SunderShape.of("ring", 24.0D, 600, YAW);
    private static final SunderShape CROSS = SunderShape.of("cross", 24.0D, 600, YAW);
    private static final SunderShape SEVERANCE = SunderShape.of("severance", 24.0D, 600, YAW);
    private static final SunderShape[] ALL = {LINE, RING, CROSS, SEVERANCE};

    @Test
    void theFrameTurnsBackIntoItself() {
        for (double s = -20.0D; s <= 20.0D; s += 3.7D) {
            for (double a = -20.0D; a <= 20.0D; a += 4.1D) {
                double x = LINE.x(s, a);
                double z = LINE.z(s, a);
                assertEquals(s, LINE.s(x, z), 1.0E-9);
                assertEquals(a, LINE.a(x, z), 1.0E-9);
            }
        }
    }

    @Test
    void theSplitOnlyEverRunsOutward() {
        for (SunderShape shape : new SunderShape[] {LINE, SEVERANCE}) {
            for (double a = -SunderShape.WIDTH; a <= SunderShape.WIDTH; a += 0.5D) {
                int previous = -1;
                for (double s = 0.0D; s <= shape.half(); s += 0.5D) {
                    int due = shape.chasmDue(s, a);
                    assertTrue(due >= previous, "a column further along never opens before one nearer the middle");
                    previous = due;
                }
            }
        }
        for (SunderShape shape : ALL) {
            for (double s = -shape.extent(); s <= shape.extent(); s += 0.5D) {
                for (double a = -shape.extent(); a <= shape.extent(); a += 0.5D) {
                    if (shape.chasm(s, a)) {
                        int due = shape.chasmDue(s, a);
                        assertTrue(due >= SunderShape.SEAM_TICKS && due <= SunderShape.SEAM_TICKS + SunderShape.OPEN_TICKS);
                    }
                }
            }
        }
    }

    @Test
    void theRingSplitsAtTheNearSideAndClosesAtTheFar() {
        double r = SunderShape.RING_RADIUS;
        assertEquals(SunderShape.SEAM_TICKS, RING.chasmDue(0.0D, -r));
        assertEquals(SunderShape.SEAM_TICKS + SunderShape.OPEN_TICKS, RING.chasmDue(0.0D, r));
        assertTrue(RING.chasmDue(r, 0.0D) > RING.chasmDue(0.0D, -r));
        assertEquals(RING.chasmDue(r, 0.0D), RING.chasmDue(-r, 0.0D), "it runs round both ways at once");
    }

    @Test
    void noPieceStandsInTheChasm() {
        for (SunderShape shape : ALL) {
            int[] seen = new int[shape.pieces()];
            for (double s = -shape.extent(); s <= shape.extent(); s += 0.25D) {
                for (double a = -shape.extent(); a <= shape.extent(); a += 0.25D) {
                    int piece = shape.piece(s, a);
                    if (piece >= 0) {
                        assertTrue(shape.chasmDistance(s, a) > 0.0D, "a piece column is outside the cut");
                        assertTrue(Math.hypot(s - shape.centreS(piece), a - shape.centreA(piece)) <= shape.pieceReach() + 1.0E-6,
                                "and inside its piece's reach");
                        seen[piece]++;
                    }
                }
            }
            for (int count : seen) {
                assertTrue(count > 100, "every piece has ground");
            }
        }
    }

    @Test
    void theLineLiftsOnlyTheFarSide() {
        assertEquals(0, LINE.piece(0.0D, SunderShape.WIDTH + 2.0D));
        assertEquals(-1, LINE.piece(0.0D, -SunderShape.WIDTH - 2.0D), "the caster's side stays");
    }

    @Test
    void theCrossLiftsItsQuartersInTurn() {
        assertEquals(4, CROSS.pieces());
        for (int p = 1; p < 4; p++) {
            assertEquals(SunderShape.LIFT_GAP, CROSS.liftAt(p) - CROSS.liftAt(p - 1));
            assertTrue(CROSS.landAt(p) > CROSS.landAt(p - 1));
        }
        assertTrue(CROSS.length() > CROSS.landAt(3));
    }

    @Test
    void rimPointsLieOnTheirPiece() {
        for (SunderShape shape : ALL) {
            for (int p = 0; p < shape.pieces(); p++) {
                for (double u = 0.0D; u < 1.0D; u += 0.01D) {
                    double[] at = shape.rim(p, u);
                    // Nudged a hair toward the middle: the rim is the boundary itself.
                    double s = at[0] + Math.signum(shape.centreS(p) - at[0]) * 0.01D;
                    double a = at[1] + Math.signum(shape.centreA(p) - at[1]) * 0.01D;
                    assertEquals(p, shape.piece(s, a), "rim point " + u + " of piece " + p);
                }
            }
        }
    }

    @Test
    void aPieceRisesHangsAndComesDownWithoutAJump() {
        for (SunderShape shape : ALL) {
            for (int p = 0; p < shape.pieces(); p++) {
                assertEquals(0.0D, shape.dy(p, shape.liftAt(p) - 0.5D), 1.0E-9, "still before its lift");
                assertEquals(-shape.drop(), shape.dy(p, shape.landAt(p)), 1.0E-9, "where it is written back on landing");
                assertEquals(-shape.drop(), shape.dy(p, shape.landAt(p) + 50.0D), 1.0E-9, "and stays there");
                double previous = shape.rise(p, 5.0D, 5.0D, shape.liftAt(p));
                for (double t = shape.liftAt(p); t <= shape.landAt(p); t += 0.05D) {
                    double now = shape.rise(p, 5.0D, 5.0D, t);
                    assertTrue(Math.abs(now - previous) < 0.25D, "no jump at t=" + t);
                    previous = now;
                }
            }
        }
    }

    @Test
    void aRaisedPieceReachesItsHeightAndASunkenOneItsDepth() {
        int rest = LINE.liftAt(0) + SunderShape.RISE + LINE.hang() / 2;
        assertEquals(SunderShape.RISE_HEIGHT, LINE.dy(0, rest), 0.6D);
        assertEquals(-SunderShape.SINK_DEPTH, SEVERANCE.dy(0, SEVERANCE.landAt(0)), 1.0E-9);
        assertEquals(SunderShape.SINK_DEPTH, SEVERANCE.drop(), 1.0E-9);
        assertEquals(0.0D, SEVERANCE.tiltA(0, SEVERANCE.liftAt(0) + 10), 1.0E-9, "a sinking piece does not sway");
    }

    @Test
    void everyBlockTakenUpIsPutBackDownLater() {
        for (SunderShape shape : ALL) {
            PrimordialEdits plan = shape.plan((x, z) -> 65, 0, 64, 0, 24, 7, 2_000_000);
            Map<Long, Integer> lifts = new HashMap<>();
            Map<Long, Integer> drops = new HashMap<>();
            Set<Long> erasedColumns = new HashSet<>();
            Set<Long> liftedColumns = new HashSet<>();
            for (int i = 0; i < plan.size(); i++) {
                long cell = plan.cellAt(i);
                int payload = plan.payloadAt(i);
                long column = BlockPos.asLong(BlockPos.getX(cell), 0, BlockPos.getZ(cell));
                if (PrimordialCell.op(payload) == PrimordialCell.ERASE) {
                    erasedColumns.add(column);
                } else if (PrimordialCell.op(payload) == PrimordialCell.CUSTOM) {
                    int arg = PrimordialCell.arg(payload);
                    assertTrue(SunderShape.pieceOf(arg) >= 0 && SunderShape.pieceOf(arg) < shape.pieces());
                    if (SunderShape.what(arg) == SunderShape.LIFT) {
                        assertNull(lifts.put(cell, plan.dueAt(i)), "a block is taken up once");
                        liftedColumns.add(column);
                    } else {
                        assertEquals(SunderShape.DROP, SunderShape.what(arg));
                        assertNull(drops.put(cell, plan.dueAt(i)), "and put down once");
                    }
                }
            }
            assertFalse(lifts.isEmpty());
            assertEquals(lifts.size(), drops.size());
            for (Map.Entry<Long, Integer> lift : lifts.entrySet()) {
                long cell = lift.getKey();
                long below = BlockPos.asLong(BlockPos.getX(cell), BlockPos.getY(cell) - shape.drop(), BlockPos.getZ(cell));
                Integer down = drops.get(below);
                assertNotNull(down, "the block taken up at " + BlockPos.of(cell) + " comes back down");
                assertTrue(down > lift.getValue(), "after it went up");
            }
            for (long column : liftedColumns) {
                assertFalse(erasedColumns.contains(column), "the chasm never opens under a piece");
            }
            for (int i = 1; i < plan.size(); i++) {
                assertTrue(plan.dueAt(i) >= plan.dueAt(i - 1), "the plan is in time order");
            }
        }
    }

    @Test
    void theCustomArgumentCarriesWhatAndWhichPiece() {
        for (int p = 0; p < 4; p++) {
            int arg = SunderShape.custom(SunderShape.DROP, p);
            assertEquals(SunderShape.DROP, SunderShape.what(arg));
            assertEquals(p, SunderShape.pieceOf(arg));
        }
    }

    @Test
    void theWorldFrameLiftIsTheSlabFrameRise() {
        for (SunderShape shape : ALL) {
            for (int p = 0; p < shape.pieces(); p++) {
                double t = shape.liftAt(p) + 23.5D;
                for (double s = -12.0D; s <= 12.0D; s += 4.5D) {
                    for (double a = -12.0D; a <= 12.0D; a += 5.5D) {
                        assertEquals(shape.rise(p, s, a, t), shape.lift(p, shape.x(s, a), shape.z(s, a), t), 1.0E-9,
                                "the mesh, the carrier and the plan see one piece in one place");
                    }
                }
            }
        }
    }
}
