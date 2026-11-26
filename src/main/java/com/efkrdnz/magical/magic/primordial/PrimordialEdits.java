package com.efkrdnz.magical.magic.primordial;

import java.util.Arrays;

/**
 * One cast's block edits, held in the order the visible front reaches them.
 *
 * <p>Every cell carries the tick it falls due, computed from the same pure function the renderer
 * draws the front with, so the ground changes where the drawing says it is changing. Applying is
 * bounded by time, not by a count: each tick takes every cell that is due, in order, until the
 * server's Primordial budget for the tick is spent ({@link PrimordialBudget}). A slow server makes
 * the wave grow more slowly; it can never make it sweep across the land from one side, because the
 * order is fixed when the plan is built and nothing is ever taken out of it.
 *
 * <p>The plan is geometric only (packed positions, due ticks, payloads), so it is built off the
 * server thread at cast start; what is actually standing in a cell is asked when it is applied.
 */
public final class PrimordialEdits {
    /** Nothing to do: a cosmetic cast, or a law that touches no ground. */
    public static final PrimordialEdits EMPTY = new PrimordialEdits(new long[0], new int[0], new int[0]);
    /** How many cells are tried between two looks at the clock. */
    private static final int CLOCK_STRIDE = 32;

    private final long[] cells;
    private final int[] due;
    private final int[] payload;
    private int next;

    private PrimordialEdits(long[] cells, int[] due, int[] payload) {
        this.cells = cells;
        this.due = due;
        this.payload = payload;
    }

    /** Writes one cell. */
    @FunctionalInterface
    public interface Writer {
        void write(long cell, int payload);
    }

    /** A source of nanoseconds, so a test can drive the clock. */
    @FunctionalInterface
    public interface Clock {
        long nanos();
    }

    public int size() { return cells.length; }
    public int remaining() { return cells.length - next; }
    public boolean done() { return next >= cells.length; }

    /** The due tick of the next cell, or {@link Integer#MAX_VALUE} when none is left. */
    public int nextDue() { return next < cells.length ? due[next] : Integer.MAX_VALUE; }

    /** The due tick of the {@code i}-th cell in order. */
    public int dueAt(int i) { return due[i]; }
    public long cellAt(int i) { return cells[i]; }
    public int payloadAt(int i) { return payload[i]; }

    /**
     * Applies every cell due at or before {@code now}, in order, until {@code deadline} on the clock.
     * Returns how many cells were taken.
     */
    public int apply(int now, Writer writer, Clock clock, long deadline) {
        int taken = 0;
        while (next < cells.length && due[next] <= now) {
            if (taken > 0 && (taken & (CLOCK_STRIDE - 1)) == 0 && clock.nanos() >= deadline) {
                break;
            }
            writer.write(cells[next], payload[next]);
            next++;
            taken++;
        }
        return taken;
    }

    /** Drops every cell not yet applied; a cast that ends early stops changing the ground. */
    public void abandon() {
        next = cells.length;
    }

    /**
     * Ends the plan at once: writes every remaining cell {@code keep} accepts (its payload), whatever
     * its due tick and whatever the clock says, and drops the rest. For a cast that ends early with
     * ground in the air - a lifted piece is kept nowhere but in its law, so a drop left unwritten is
     * ground lost for good. Returns how many cells were written.
     */
    public int finish(Writer writer, java.util.function.IntPredicate keep) {
        int written = 0;
        for (; next < cells.length; next++) {
            if (keep.test(payload[next])) {
                writer.write(cells[next], payload[next]);
                written++;
            }
        }
        return written;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Collects cells in any order; {@link #build} sorts them by due tick, keeping insertion order among equals. */
    public static final class Builder {
        private long[] cells = new long[1024];
        private int[] due = new int[1024];
        private int[] payload = new int[1024];
        private int size;
        private int cap = Integer.MAX_VALUE;

        /** No more than this many cells are kept: the earliest due, the rest refused. */
        public Builder cap(int cap) {
            this.cap = Math.max(0, cap);
            return this;
        }

        public Builder add(long cell, int dueTick, int cellPayload) {
            if (size == cells.length) {
                int grown = cells.length * 2;
                cells = Arrays.copyOf(cells, grown);
                due = Arrays.copyOf(due, grown);
                payload = Arrays.copyOf(payload, grown);
            }
            cells[size] = cell;
            // A cell may fall due inside the omen (negative), never before it began.
            due[size] = Math.max(-PrimordialRules.OMEN, dueTick);
            payload[size] = cellPayload;
            size++;
            return this;
        }

        public int size() {
            return size;
        }

        public PrimordialEdits build() {
            // A key packs the due tick over the insertion index, so one primitive sort is stable.
            long[] keys = new long[size];
            for (int i = 0; i < size; i++) {
                keys[i] = ((long) due[i] << 32) | (i & 0xFFFFFFFFL);
            }
            Arrays.sort(keys);
            int kept = Math.min(size, cap);
            long[] outCells = new long[kept];
            int[] outDue = new int[kept];
            int[] outPayload = new int[kept];
            for (int i = 0; i < kept; i++) {
                int index = (int) keys[i];
                outCells[i] = cells[index];
                outDue[i] = due[index];
                outPayload[i] = payload[index];
            }
            return new PrimordialEdits(outCells, outDue, outPayload);
        }
    }
}
