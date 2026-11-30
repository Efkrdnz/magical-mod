package com.efkrdnz.magical.boss.lacuna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The globe's room is closed off: nothing moving face to face gets in or out of it. */
class GlobeShapeTest {

    private static final int[][] FACES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    @Test
    @DisplayName("no face-to-face path leads from the room to anything outside it")
    void theRoomIsWatertight() {
        for (int radius = GlobeShape.SMALLEST; radius <= 12; radius++) {
            GlobeShape shape = new GlobeShape(radius);
            // Flood the room from its middle through every cell that is not floor or shell.
            ArrayDeque<int[]> open = new ArrayDeque<>();
            Set<Long> seen = new HashSet<>();
            open.add(new int[] {0, 1, 0});
            seen.add(key(0, 1, 0));
            while (!open.isEmpty()) {
                int[] at = open.poll();
                GlobeShape.Cell cell = shape.at(at[0], at[1], at[2]);
                assertEquals(GlobeShape.Cell.HOLLOW, cell, "R=" + radius + " leaks to " + at[0] + "," + at[1] + "," + at[2]);
                for (int[] face : FACES) {
                    int x = at[0] + face[0];
                    int y = at[1] + face[1];
                    int z = at[2] + face[2];
                    GlobeShape.Cell next = shape.at(x, y, z);
                    if (next != GlobeShape.Cell.SHELL && next != GlobeShape.Cell.FLOOR && seen.add(key(x, y, z))) {
                        open.add(new int[] {x, y, z});
                    }
                }
            }
            assertTrue(seen.size() > 50, "R=" + radius + " has almost no room");
        }
    }

    @Test
    @DisplayName("the room is closed before it is emptied, and emptied from the top down")
    void thePlanClosesThenEmptiesTopDown() {
        List<GlobeShape.Placed> plan = new GlobeShape(10).plan();
        int firstHollow = -1;
        for (int i = 0; i < plan.size(); i++) {
            if (plan.get(i).cell() == GlobeShape.Cell.HOLLOW) {
                firstHollow = i;
                break;
            }
        }
        assertTrue(firstHollow > 0, "nothing closes the room");
        for (int i = firstHollow; i < plan.size(); i++) {
            assertEquals(GlobeShape.Cell.HOLLOW, plan.get(i).cell(), "a wall is taken after the room was opened");
            if (i > firstHollow) {
                assertTrue(plan.get(i).dy() <= plan.get(i - 1).dy(), "the room is not emptied from the top down");
            }
        }
    }

    @Test
    @DisplayName("the Lacuna's arena has room for a fight")
    void theArenaHasRoomForAFight() {
        GlobeShape shape = new GlobeShape(GlobeShape.DEFAULT);
        assertTrue(shape.floorWidth() > 50.0, "the floor is " + shape.floorWidth());
        assertTrue(shape.radius() - shape.floorOffset() >= 40, "the dome is too low");
        assertTrue(shape.holds(0.0, 1.0, 0.0));
        assertFalse(shape.holds(0.0, shape.floorOffset() - 1.0, 0.0), "below the floor is not the room");
        assertFalse(shape.holds(GlobeShape.DEFAULT, 1.0, 0.0), "the wall is not the room");
        assertEquals(GlobeShape.SMALLEST, new GlobeShape(1).radius());
        assertEquals(GlobeShape.LARGEST, new GlobeShape(99).radius());
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 512) << 20) | ((long) (y + 512) << 10) | (z + 512);
    }
}
