package com.efkrdnz.magical.magic.kinesis.soul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Cell;
import com.efkrdnz.magical.magic.kinesis.soul.GolemPlan.Part;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GolemPlanTest {
    /** What the hand of Tier 5 lifts, and a little more. */
    private static final int MOST = 330;

    @Test
    void everyBlockIsUsedOnceAndNoneShareAPlace() {
        for (int n = 1; n <= MOST; n++) {
            GolemPlan plan = GolemPlan.of(n);
            assertEquals(n, plan.cells().size(), "of " + n);
            for (Cell cell : plan.cells()) {
                assertTrue(cell.y() >= 0 && cell.y() < plan.height());
            }
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < i; j++) {
                    Cell a = plan.cells().get(i);
                    Cell b = plan.cells().get(j);
                    assertTrue(Math.abs(a.x() - b.x()) > 0.49D || a.y() != b.y() || Math.abs(a.z() - b.z()) > 0.49D, n + ": " + a + " is in " + b);
                }
            }
            assertEquals(0, plan.cells().stream().mapToInt(Cell::y).min().orElse(-1), n + " does not stand on the ground");
        }
    }

    @Test
    void aWholeOneHasAllOfItsParts() {
        assertTrue(GolemPlan.WHOLE <= 9, "it takes " + GolemPlan.WHOLE + " to be whole");
        for (int n : new int[] {GolemPlan.WHOLE, 27, 100, MOST}) {
            Set<Part> parts = new HashSet<>();
            GolemPlan.of(n).cells().forEach(cell -> parts.add(cell.part()));
            assertEquals(Part.values().length, parts.size(), n + " has only " + parts);
        }
    }

    @Test
    void moreMakesItNoSmallerAndNoWeaker() {
        GolemPlan last = GolemPlan.of(1);
        for (int n = 2; n <= MOST; n++) {
            GolemPlan plan = GolemPlan.of(n);
            assertTrue(plan.height() >= last.height(), n + " is shorter than one fewer");
            assertTrue(plan.health() > last.health() && plan.force() > last.force());
            last = plan;
        }
        assertTrue(last.height() >= 8 && last.height() <= 18, "the largest is " + last.height());
    }

    @Test
    void theTwoSidesMatch() {
        for (int n : new int[] {9, 27, 64, 200}) {
            GolemPlan plan = GolemPlan.of(n);
            assertEquals(count(plan, Part.LEFT_ARM), count(plan, Part.RIGHT_ARM));
            assertEquals(count(plan, Part.LEFT_LEG), count(plan, Part.RIGHT_LEG));
        }
    }

    @Test
    void whatIsLeftOverIsAHumpAndNotATail() {
        for (int n = 20; n <= MOST; n++) {
            GolemPlan plan = GolemPlan.of(n);
            assertTrue(plan.depth() <= plan.width(), n + " is " + plan.width() + " wide and " + plan.depth() + " deep");
        }
    }

    private static long count(GolemPlan plan, Part part) {
        return plan.cells().stream().filter(cell -> cell.part() == part).count();
    }
}
