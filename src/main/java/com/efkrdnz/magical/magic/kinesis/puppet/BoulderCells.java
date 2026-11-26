package com.efkrdnz.magical.magic.kinesis.puppet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where each block of a boulder sits: the cells of a grid nearest its middle, nearest first, so that any number of
 * them is a ball. Pure; {@code PuppetryTest} pins it.
 */
public final class BoulderCells {
    private static final Map<Integer, List<int[]>> MADE = new ConcurrentHashMap<>();

    private BoulderCells() {}

    /** So many cells about the middle, each {x, y, z}. */
    public static List<int[]> of(int count) {
        return MADE.computeIfAbsent(Math.max(0, count), BoulderCells::make);
    }

    private static List<int[]> make(int count) {
        int reach = (int) Math.ceil(Math.cbrt(Math.max(1, count)) * 0.75D) + 1;
        List<int[]> cells = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) {
            for (int y = -reach; y <= reach; y++) {
                for (int z = -reach; z <= reach; z++) {
                    cells.add(new int[] {x, y, z});
                }
            }
        }
        cells.sort(Comparator.<int[]>comparingInt(cell -> cell[0] * cell[0] + cell[1] * cell[1] + cell[2] * cell[2])
                .thenComparingInt(cell -> cell[1]).thenComparingInt(cell -> cell[0]).thenComparingInt(cell -> cell[2]));
        return List.copyOf(cells.subList(0, Math.min(count, cells.size())));
    }

    /** How big each block is drawn, so the ball is as wide as the boulder. */
    public static float scale(int count, float radius) {
        double far = 0.5D;
        for (int[] cell : of(count)) {
            far = Math.max(far, Math.sqrt(cell[0] * cell[0] + cell[1] * cell[1] + cell[2] * cell[2]) + 0.5D);
        }
        return (float) (radius / far);
    }
}
