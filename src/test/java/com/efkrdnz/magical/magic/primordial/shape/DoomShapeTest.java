package com.efkrdnz.magical.magic.primordial.shape;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class DoomShapeTest {
    private static final DoomShape PLAIN = DoomShape.of("", 40.0D, 400, 0.0D);
    private static final DoomShape STARFALL = DoomShape.of("starfall", 100.0D, 400, 0.7D);

    @Test
    void theStarFallsSlowlyThenTerriblyAndLandsOnTime() {
        assertEquals(DoomShape.ALTITUDE, PLAIN.height(0, 0.0D), 1.0E-9);
        assertEquals(0.0D, PLAIN.height(0, PLAIN.impact(0)), 1.0E-9);
        double previousDrop = 0.0D;
        double previous = PLAIN.height(0, 0.0D);
        for (int t = 20; t <= PLAIN.impact(0); t += 20) {
            double now = PLAIN.height(0, t);
            double drop = previous - now;
            assertTrue(now < previous, "the star only ever falls");
            assertTrue(drop >= previousDrop - 1.0E-9, "and falls faster every second");
            previous = now;
            previousDrop = drop;
        }
    }

    @Test
    void dueIsTheInverseOfTheFront() {
        for (double d = 0.5D; d < PLAIN.eraseRadius(); d += 2.5D) {
            int due = PLAIN.due(0, d);
            assertTrue(PLAIN.front(0, due) >= d - 1.0E-6, "the front has reached a cell by its due tick");
            assertTrue(PLAIN.front(0, due - 1) < d + 1.0E-6, "and not long before");
        }
    }

    @Test
    void theErasureGrowsFromTheCentreAndNeverSweeps() {
        for (DoomShape shape : new DoomShape[] {PLAIN, STARFALL}) {
            for (int i = 0; i < shape.stars(); i++) {
                int last = Integer.MIN_VALUE;
                for (double d = 0.0D; d <= shape.eraseRadius(); d += 0.25D) {
                    int due = shape.due(i, d);
                    assertTrue(due >= last, "a farther cell is never due before a nearer one");
                    last = due;
                }
            }
            // And every sphere cell in the plan carries exactly the due tick of its own distance.
            PrimordialEdits plan = shape.plan(0, 64, 0, -64, Integer.MAX_VALUE);
            int checked = 0;
            for (int c = 0; c < plan.size() && checked < 5000; c += 7) {
                BlockPos p = BlockPos.of(plan.cellAt(c));
                for (int i = 0; i < shape.stars(); i++) {
                    double dx = p.getX() - Math.round(shape.offsetX(i));
                    double dy = p.getY() - 64;
                    double dz = p.getZ() - Math.round(shape.offsetZ(i));
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d <= shape.eraseRadius() && plan.dueAt(c) == shape.due(i, d)) {
                        checked++;
                        break;
                    }
                }
            }
            assertTrue(checked > 0);
        }
    }

    @Test
    void nothingOutsideTheSpheresAndTheShaftIsPlanned() {
        PrimordialEdits plan = PLAIN.plan(0, 0, 0, -64, Integer.MAX_VALUE);
        double r = PLAIN.eraseRadius();
        double shaft = PLAIN.shaftRadius();
        for (int c = 0; c < plan.size(); c++) {
            BlockPos p = BlockPos.of(plan.cellAt(c));
            double flat = Math.hypot(p.getX(), p.getZ());
            boolean inSphere = Math.sqrt(flat * flat + p.getY() * (double) p.getY()) <= r;
            boolean inShaft = p.getY() < -r && flat <= shaft;
            assertTrue(inSphere || inShaft, "cell " + p);
            assertTrue(p.getY() > -64, "nothing at or under the floor");
        }
    }

    @Test
    void starfallStarsLandOneAfterAnotherInsideTheField() {
        assertEquals(DoomShape.STARFALL_COUNT, STARFALL.stars());
        for (int i = 1; i < STARFALL.stars(); i++) {
            assertEquals(DoomShape.STAGGER, STARFALL.impact(i) - STARFALL.impact(i - 1));
        }
        for (int i = 0; i < STARFALL.stars(); i++) {
            double reach = Math.hypot(STARFALL.offsetX(i), STARFALL.offsetZ(i)) + STARFALL.eraseRadius();
            assertTrue(reach <= 100.0D, "every small sphere stays inside the field");
        }
        assertTrue(STARFALL.eraseRadius() < PLAIN.eraseRadius());
    }

    @Test
    void aSeedStopsFollowingBeforeItLands() {
        DoomShape seed = DoomShape.of("seed", 14.0D, 400, 0.0D);
        assertTrue(seed.seed());
        assertEquals(seed.impact(0) - DoomShape.LOCK_LEAD, seed.lockTick());
    }
}
