package com.efkrdnz.magical.magic.primordial.shape;

import static org.junit.jupiter.api.Assertions.*;

import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class BeforeShapeTest {
    private static final BeforeShape NAMED = BeforeShape.of("", 40.0D, 1200);
    private static final BeforeShape SILENCE = BeforeShape.of("silence", 80.0D, 1200);
    private static final BeforeShape UNMADE = BeforeShape.of("unmade", 20.0D, 1200);
    /** Open ground at 64, with a tree of leaves standing to 70 at the origin column. */
    private static final BeforeShape.Heights FIELD = new BeforeShape.Heights() {
        @Override
        public int top(int x, int z) {
            return x == 0 && z == 0 ? 70 : 64;
        }

        @Override
        public int ground(int x, int z) {
            return 64;
        }
    };

    @Test
    void theFrontRunsFromTheCentreToTheRimInFourSeconds() {
        assertEquals(0.0D, NAMED.front(0.0D), 1.0E-9);
        assertEquals(NAMED.radius(), NAMED.front(BeforeShape.FRONT_TICKS), 1.0E-9);
        double last = 0.0D;
        for (int t = 1; t <= BeforeShape.FRONT_TICKS; t++) {
            assertTrue(NAMED.front(t) > last, "the front only goes outward");
            last = NAMED.front(t);
        }
        assertTrue(NAMED.front(BeforeShape.FRONT_TICKS / 4.0D) > NAMED.radius() / 4.0D, "fast at first, settling");
    }

    @Test
    void dueIsTheFrontInverted() {
        for (double d = 0.0D; d <= NAMED.radius(); d += 1.5D) {
            int due = NAMED.due(d);
            assertTrue(NAMED.front(due) >= d - 1.0E-6, "the front has reached " + d + " by its due tick");
            assertTrue(due == 0 || NAMED.front(due - 1) < d + 1.0E-6, "and not a tick before");
        }
    }

    @Test
    void theReturnRunsRimInwardOnceTheLawEnds() {
        int end = NAMED.length();
        assertEquals(NAMED.radius(), NAMED.held(end - 1), 1.0E-9);
        assertEquals(0.0D, NAMED.held(end + BeforeShape.RETURN_TICKS), 1.0E-9);
        double last = NAMED.radius();
        for (int t = end; t <= end + BeforeShape.RETURN_TICKS; t += 5) {
            assertTrue(NAMED.held(t) <= last + 1.0E-9, "the clay only gives way inward");
            last = NAMED.held(t);
        }
        assertTrue(NAMED.changed(NAMED.radius() * 0.2D, end + 10), "the heart still holds early in the return");
        assertFalse(NAMED.changed(NAMED.radius() * 0.98D, end + 30), "the rim has gone back");
    }

    @Test
    void aBodyIsInsideTheHemisphereAndALittleUnderIt() {
        assertTrue(NAMED.inside(10.0D, 5.0D, -10.0D));
        assertTrue(NAMED.inside(0.0D, -BeforeShape.BELOW + 1.0D, 0.0D), "a little under the centre");
        assertFalse(NAMED.inside(0.0D, -BeforeShape.BELOW - 2.0D, 0.0D), "the dome is cut under the centre");
        assertFalse(NAMED.inside(NAMED.radius() + 1.0D, 0.0D, 0.0D), "outside the rim");
        assertFalse(NAMED.inside(0.0D, NAMED.radius() + 1.0D, 0.0D), "over the top");
    }

    @Test
    void theLawHoldsForItsLengthAndTheDomeFadesWithTheReturn() {
        assertFalse(NAMED.holds(-1.0D));
        assertTrue(NAMED.holds(0.0D));
        assertFalse(NAMED.holds(NAMED.length()));
        assertTrue(NAMED.dome(-60.0D, 120) < NAMED.dome(-10.0D, 120), "the dome gathers through the omen");
        assertEquals(1.0D, NAMED.dome(BeforeShape.RISE_TICKS, 120), 1.0E-9);
        assertEquals(0.0D, NAMED.dome(NAMED.length() + BeforeShape.RETURN_TICKS, 120), 1.0E-9);
    }

    @Test
    void thePlanTurnsEachColumnFromItsTopToBelowTheGroundTopFirst() {
        PrimordialEdits plan = NAMED.plan(FIELD, 0, 64, 0, Integer.MAX_VALUE);
        int tree = 0;
        int open = 0;
        int lastDue = -1;
        for (int i = 0; i < plan.size(); i++) {
            assertTrue(plan.dueAt(i) >= lastDue, "front-ordered");
            lastDue = plan.dueAt(i);
            assertEquals(PrimordialCell.CUSTOM, PrimordialCell.op(plan.payloadAt(i)));
            assertEquals(BeforeShape.TRANSMUTE, PrimordialCell.arg(plan.payloadAt(i)));
            long cell = plan.cellAt(i);
            if (BlockPos.getX(cell) == 0 && BlockPos.getZ(cell) == 0) {
                tree++;
            } else if (BlockPos.getX(cell) == 10 && BlockPos.getZ(cell) == 0) {
                open++;
            }
        }
        assertEquals(69 - (63 - BeforeShape.DEPTH) + 1, tree, "the tree column from its top leaf to three under the ground");
        assertEquals(BeforeShape.DEPTH + 1, open, "open ground: the surface and three under it");
    }

    @Test
    void aColumnNearTheRimIsCutAtTheDome() {
        BeforeShape.Heights tower = new BeforeShape.Heights() {
            @Override
            public int top(int x, int z) {
                return 200;
            }

            @Override
            public int ground(int x, int z) {
                return 200;
            }
        };
        PrimordialEdits plan = NAMED.plan(tower, 0, 64, 0, Integer.MAX_VALUE);
        assertTrue(plan.size() > 0);
        for (int i = 0; i < plan.size(); i++) {
            long cell = plan.cellAt(i);
            double d = Math.hypot(BlockPos.getX(cell), BlockPos.getZ(cell));
            assertTrue(BlockPos.getY(cell) <= 64 + NAMED.domeHeight(d) + 1.0E-9, "nothing above the dome turns");
        }
    }

    @Test
    void silenceChangesNothingAndTheOtherPerksDo() {
        assertFalse(SILENCE.changes());
        assertSame(PrimordialEdits.EMPTY, SILENCE.plan(FIELD, 0, 64, 0, Integer.MAX_VALUE));
        assertFalse(SILENCE.changed(1.0D, 50.0D));
        assertTrue(UNMADE.changes() && UNMADE.unmade());
        assertTrue(BeforeShape.of("first_clay", 40.0D, 1200).clay());
        assertEquals(BeforeShape.Mode.NAMED, BeforeShape.of("", 40.0D, 1200).mode());
    }
}
