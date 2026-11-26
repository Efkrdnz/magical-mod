package com.efkrdnz.magical.magic.apex;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;

/** Nearest-first erosion with exact integrity, crack stages, a hard budget and two refusal retries. */
public final class ErosionPlan {
    public enum Result { CHANGED, REFUSED, WAIT }

    public static final class Cell {
        private final BlockPos pos;
        private final double distance;
        private final double original;
        private double integrity;
        private int refusals;

        private Cell(BlockPos pos, double integrity, double distance) {
            this.pos = pos.immutable();
            this.integrity = integrity;
            this.original = integrity;
            this.distance = distance;
        }

        public BlockPos pos() { return pos; }
        public double distance() { return distance; }
        public double integrity() { return integrity; }
        public int refusals() { return refusals; }
        public int crackStage(double originalIntegrity) { return ErosionPlan.crackStage(originalIntegrity, integrity); }
        /** The crack stage against the integrity the cell started with. */
        public int crackStage() { return ErosionPlan.crackStage(original, integrity); }
    }

    private final Map<BlockPos, Cell> cells = new LinkedHashMap<>();

    public static double integrity(double hardness) {
        return Math.max(4.0D, Math.min(80.0D, hardness * 8.0D));
    }

    public static int crackStage(double original, double remaining) {
        if (original <= 0.0D || remaining >= original) {
            return 0;
        }
        return Math.max(0, Math.min(9, (int) Math.floor((1.0D - remaining / original) * 10.0D)));
    }

    public void add(BlockPos pos, double hardness, double distance) {
        cells.putIfAbsent(pos.immutable(), new Cell(pos, integrity(hardness), distance));
    }

    public void expose(BlockPos pos, double amount) {
        Cell cell = cells.get(pos);
        if (cell != null) {
            cell.integrity -= Math.max(0.0D, amount);
        }
    }

    public int advance(int budget, Function<Cell, Result> action) {
        int changed = 0;
        List<Cell> ready = new ArrayList<>(cells.values());
        ready.removeIf(cell -> cell.integrity > 0.0D);
        ready.sort(Comparator.comparingDouble(Cell::distance));
        for (Cell cell : ready) {
            if (changed >= budget) {
                break;
            }
            Result result = action.apply(cell);
            if (result == Result.WAIT) {
                break;
            }
            if (result == Result.CHANGED) {
                cells.remove(cell.pos);
                changed++;
            } else if (++cell.refusals > 2) {
                cells.remove(cell.pos);
            }
        }
        return changed;
    }

    /** The cells still standing, for drawing their cracks. */
    public java.util.Collection<Cell> cells() {
        return java.util.Collections.unmodifiableCollection(cells.values());
    }

    /** The cell at a position, or null. */
    public Cell get(BlockPos pos) {
        return cells.get(pos);
    }

    public boolean contains(BlockPos pos) {
        return cells.containsKey(pos);
    }

    public int size() {
        return cells.size();
    }
}
