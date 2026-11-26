package com.efkrdnz.magical.magic.primordial.shape;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class DawnShapeTest {
    private static final DawnShape PLAIN = DawnShape.of("", 60.0D, 800);
    private static final DawnShape NOON = DawnShape.of("noon", 60.0D, 500);
    private static final DawnShape DUSK = DawnShape.of("long_dusk", 60.0D, 2400);
    private static final DawnShape BLACK = DawnShape.of("black_sun", 60.0D, 800);

    @Test
    void thePlainSunRisesOutOfTheAimAndNeverSinks() {
        assertEquals(3.0D, PLAIN.sunY(0.0D), 1.0E-9);
        double previous = PLAIN.sunY(0.0D);
        for (int t = 10; t <= PLAIN.length(); t += 10) {
            double now = PLAIN.sunY(t);
            assertTrue(now >= previous - 1.0E-9, "the sun only climbs");
            assertEquals(0.0D, PLAIN.sunX(t), 1.0E-9);
            assertEquals(0.0D, PLAIN.sunZ(t), 1.0E-9);
            previous = now;
        }
        assertEquals(DawnShape.PEAK, PLAIN.sunY(PLAIN.length()), 1.0E-9);
    }

    @Test
    void noonStandsOverheadFromTheFirstTick() {
        for (int t = 0; t <= NOON.length(); t += 25) {
            assertEquals(DawnShape.PEAK, NOON.sunY(t), 1.0E-9);
        }
    }

    @Test
    void longDuskCrossesFromEastToWestLowOverTheGround() {
        assertTrue(DUSK.sunX(0.0D) > 0.0D, "it rises in the east");
        assertTrue(DUSK.sunX(DUSK.length()) < 0.0D, "and sets in the west");
        for (int t = 0; t <= DUSK.length(); t += 100) {
            assertTrue(DUSK.sunY(t) < DawnShape.PEAK * 0.2D, "and stays low the whole way");
            assertTrue(DUSK.sunY(t) >= 6.0D - 1.0E-9);
        }
    }

    @Test
    void theLightComesUpAndGoesOut() {
        assertEquals(0.0D, PLAIN.intensity(0.0D), 1.0E-9);
        assertEquals(1.0D, PLAIN.intensity(DawnShape.FADE_TICKS), 1.0E-9);
        assertEquals(1.0D, PLAIN.intensity(PLAIN.length()), 1.0E-9);
        assertEquals(0.0D, PLAIN.intensity(PLAIN.length() + DawnShape.FADE_TICKS), 1.0E-9);
    }

    @Test
    void dueIsTheInverseOfTheFront() {
        for (DawnShape shape : new DawnShape[] {PLAIN, NOON, DUSK}) {
            for (double d = 0.5D; d < shape.radius(); d += 1.5D) {
                int due = shape.due(d);
                assertTrue(shape.front(due) >= d - 1.0E-6, "the front has reached a column by its due tick");
                assertTrue(shape.front(due - 1) < d + 1.0E-6, "and not long before");
            }
        }
    }

    @Test
    void theBurnRunsOutInRingsAndNeverSweepsAcross() {
        PrimordialEdits plan = PLAIN.plan(0, 0, Integer.MAX_VALUE);
        assertTrue(plan.size() > 0);
        for (int c = 0; c < plan.size(); c += 3) {
            BlockPos p = BlockPos.of(plan.cellAt(c));
            int stage = PrimordialCell.arg(plan.payloadAt(c));
            assertEquals(PrimordialCell.COLUMN, PrimordialCell.op(plan.payloadAt(c)));
            double d = Math.hypot(p.getX(), p.getZ());
            assertTrue(d <= PLAIN.radius() + 1.0E-9, "nothing outside the reach");
            int expected = PLAIN.due(d) + DawnShape.jitter(p.getX(), p.getZ(), stage) + stage * DawnShape.STAGE_GAP;
            assertEquals(expected, plan.dueAt(c), "each step is due when its ring is reached, never by a side");
        }
        // Opposite sides of the same ring burn at the same time, give or take the fray.
        assertEquals(PLAIN.due(40.0D), PLAIN.due(Math.hypot(-40.0D, 0.0D)));
    }

    @Test
    void everyColumnTakesEveryStage() {
        PrimordialEdits plan = PLAIN.plan(10, -4, Integer.MAX_VALUE);
        int columns = 0;
        for (int dx = -60; dx <= 60; dx++) {
            for (int dz = -60; dz <= 60; dz++) {
                if (dx * dx + dz * dz <= 3600) {
                    columns++;
                }
            }
        }
        assertEquals(columns * DawnShape.STAGES, plan.size());
    }

    @Test
    void theBlackSunBurnsNoGround() {
        assertTrue(BLACK.black());
        assertEquals(0, BLACK.plan(0, 0, Integer.MAX_VALUE).size());
    }

    @Test
    void theFrayIsBoundedAndTheSameEveryTime() {
        for (int x = -50; x <= 50; x += 7) {
            for (int z = -50; z <= 50; z += 5) {
                for (int stage = 0; stage < DawnShape.STAGES; stage++) {
                    int j = DawnShape.jitter(x, z, stage);
                    assertTrue(j >= 0 && j <= DawnShape.JITTER);
                    assertEquals(j, DawnShape.jitter(x, z, stage));
                }
            }
        }
    }
}
