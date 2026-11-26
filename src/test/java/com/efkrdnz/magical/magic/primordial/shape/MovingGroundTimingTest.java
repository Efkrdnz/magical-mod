package com.efkrdnz.magical.magic.primordial.shape;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * The contract between the server's plan, each client's drawn copy and the bodies carried on moving
 * ground (Sunder's slabs, Genesis's islands). A piece's ground starts coming out {@link MovingGround#prelift}
 * ticks before it lifts, under a copy every client has already taken, and is written back where it lands.
 */
class MovingGroundTimingTest {
    private static final GenesisIslands ISLANDS = GenesisIslands.of(90.0D, 0.7D);
    private static final GenesisIslands GREAT_ISLANDS = GenesisIslands.of(135.0D, 0.7D);
    private static final MovingGround[] ALL = {
            ISLANDS,
            SunderShape.of("", 100.0D, 600, 0.7D),
            SunderShape.of("ring", 100.0D, 600, 0.7D),
            SunderShape.of("cross", 100.0D, 600, 0.7D),
            SunderShape.of("severance", 100.0D, 600, 0.7D)};
    /** Ticks a client is given at least to bake its copy between taking it and the removal. */
    private static final int BAKE_TIME = 15;

    private static PrimordialEdits plan(MovingGround shape, int hill) {
        MovingGround.Heights heights = (x, z) -> 65 + hill;
        return shape instanceof SunderShape sunder ? sunder.plan(heights, 0, 64, 0, 24, 7, Integer.MAX_VALUE)
                : ((GenesisIslands) shape).plan(heights, 0, 64, 0, Integer.MAX_VALUE);
    }

    @Test
    void aPieceIsCopiedWithTimeToBakeBeforeItsGroundComesOut() {
        for (MovingGround shape : ALL) {
            assertTrue(shape.prelift() > 0, "the ground comes out under the copy, before the lift");
            assertTrue(shape.lead() - shape.prelift() >= BAKE_TIME,
                    "a client copies " + shape.lead() + " ticks ahead and has " + (shape.lead() - shape.prelift()) + " to bake");
            for (int p = 0; p < shape.pieces(); p++) {
                assertTrue(shape.liftAt(p) - shape.lead() >= -PrimordialRules.OMEN, "a copy is taken while the cast exists, omen included");
            }
        }
    }

    @Test
    void aSlabHangsSecondsNotTheWholeCast() {
        SunderShape line = SunderShape.of("", 100.0D, 600, 0.7D);
        assertEquals(150, line.hang(), "a quarter of the default duration");
        assertEquals(60, SunderShape.of("", 100.0D, 200, 0.7D).hang(), "never under three seconds");
    }

    @Test
    void aSlabStartsComingOutInsideTheOmenSoItIsGoneBeforeItRises() {
        SunderShape line = SunderShape.of("", 100.0D, 600, 0.7D);
        assertTrue(line.removeFrom(0) < 0, "the first slab's ground starts coming out during the omen");
        assertTrue(line.removeFrom(0) > -PrimordialRules.OMEN, "but after the omen began");
    }

    @Test
    void theGroundComesOutBetweenItsRemovalAndJustAfterItsLiftAndGoesBackAsItLands() {
        for (MovingGround shape : ALL) {
            PrimordialEdits plan = plan(shape, 0);
            int lifts = 0;
            for (int i = 0; i < plan.size(); i++) {
                int payload = plan.payloadAt(i);
                if (PrimordialCell.op(payload) != PrimordialCell.CUSTOM) {
                    continue;
                }
                int arg = PrimordialCell.arg(payload);
                int p = MovingGround.pieceOf(arg);
                int due = plan.dueAt(i);
                if (MovingGround.what(arg) == MovingGround.LIFT) {
                    lifts++;
                    assertTrue(due >= Math.max(-PrimordialRules.OMEN, shape.removeFrom(p)) && due <= shape.liftAt(p) + 6,
                            "piece " + p + " lifted at " + due + ", removal " + shape.removeFrom(p) + ".." + (shape.liftAt(p) + 6));
                } else {
                    assertTrue(due >= shape.landAt(p) && due <= shape.landAt(p) + 3, "piece " + p + " written back at " + due);
                }
            }
            assertTrue(lifts > 0);
        }
    }

    @Test
    void theRemovalIsSpreadOverThePreliftNotHeapedOnOneTick() {
        PrimordialEdits plan = plan(SunderShape.of("", 100.0D, 600, 0.7D), 28);
        int[] perTick = new int[2000];
        int lifts = 0;
        for (int i = 0; i < plan.size(); i++) {
            int arg = PrimordialCell.arg(plan.payloadAt(i));
            if (PrimordialCell.op(plan.payloadAt(i)) == PrimordialCell.CUSTOM && MovingGround.what(arg) == MovingGround.LIFT) {
                perTick[plan.dueAt(i) + PrimordialRules.OMEN]++;
                lifts++;
            }
        }
        int most = 0;
        for (int n : perTick) {
            most = Math.max(most, n);
        }
        // Six ticks of lift put a sixth of the slab on each; spread over the prelift it is a fraction of that.
        assertTrue(most < lifts / 20, "the busiest tick takes " + most + " of " + lifts);
    }

    @Test
    void anIslandsCopyBoundsHoldEveryColumnOfIt() {
        int r = (int) Math.ceil(ISLANDS.extent());
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int p = ISLANDS.pieceAt(dx, dz);
                if (p >= 0) {
                    assertTrue(Math.abs(dx - ISLANDS.centreX(p)) <= ISLANDS.reach(p) + 1.0D
                            && Math.abs(dz - ISLANDS.centreZ(p)) <= ISLANDS.reach(p) + 1.0D, "column " + dx + "," + dz + " of island " + p);
                }
            }
        }
    }

    @Test
    void theFastIslandTestAnswersAsTheOldOne() {
        int r = (int) Math.ceil(ISLANDS.extent());
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                assertEquals(reference(ISLANDS, dx, dz), ISLANDS.pieceAt(dx, dz), "column " + dx + "," + dz);
            }
        }
    }

    private static int reference(GenesisIslands islands, double dx, double dz) {
        for (int p = 0; p < islands.pieces(); p++) {
            double ox = dx - islands.centreX(p);
            double oz = dz - islands.centreZ(p);
            double d = Math.hypot(ox, oz);
            if (d <= islands.size(p) * 1.2D && d < islands.edge(p, Math.atan2(oz, ox))) {
                return p;
            }
        }
        return -1;
    }

    @Test
    void theGreatestArchipelagoOverHillsFitsUnderItsCap() {
        // GenesisLaw caps the islands at 1.5M cells; a capped plan drops its latest cells, which are the
        // landings - islands lifted and never put back.
        int cells = plan(GREAT_ISLANDS, 28).size();
        assertTrue(cells < 1_500_000, cells + " cells");
    }

    @Test
    void everyLiftedBlockHasItsLandingInThePlan() {
        PrimordialEdits plan = plan(ISLANDS, 12);
        java.util.Set<Long> lifted = new java.util.HashSet<>();
        java.util.Set<Long> dropped = new java.util.HashSet<>();
        for (int i = 0; i < plan.size(); i++) {
            int arg = PrimordialCell.arg(plan.payloadAt(i));
            long cell = plan.cellAt(i);
            int p = MovingGround.pieceOf(arg);
            if (MovingGround.what(arg) == MovingGround.LIFT) {
                lifted.add(BlockPos.asLong(BlockPos.getX(cell), BlockPos.getY(cell) + ISLANDS.landing(p), BlockPos.getZ(cell)));
            } else {
                dropped.add(cell);
            }
        }
        assertEquals(lifted, dropped);
    }
}
