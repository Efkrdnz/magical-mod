package com.efkrdnz.magical.magic.apex;

import java.util.Arrays;

/** Named, contiguous phases of one catastrophe. Ticks at a boundary belong to the new phase. */
public final class CatastropheTimeline {
    public record Phase(String name, int start, int end) {
        public Phase {
            if (name == null || name.isBlank() || start < 0 || end <= start) {
                throw new IllegalArgumentException("invalid catastrophe phase");
            }
        }

        public int ticks() {
            return end - start;
        }

        public boolean contains(int tick) {
            return tick >= start && tick < end;
        }
    }

    public record Length(String name, int ticks) {
        public Length {
            if (name == null || name.isBlank() || ticks <= 0) {
                throw new IllegalArgumentException("invalid catastrophe phase length");
            }
        }
    }

    private final Phase[] phases;
    private final int total;

    public CatastropheTimeline(Length... lengths) {
        if (lengths.length == 0) {
            throw new IllegalArgumentException("a catastrophe needs at least one phase");
        }
        phases = new Phase[lengths.length];
        int at = 0;
        for (int i = 0; i < lengths.length; i++) {
            Length length = lengths[i];
            phases[i] = new Phase(length.name(), at, at + length.ticks());
            at += length.ticks();
        }
        total = at;
    }

    public Phase phaseAt(int tick) {
        int safe = Math.max(0, Math.min(total - 1, tick));
        for (Phase phase : phases) {
            if (phase.contains(safe)) {
                return phase;
            }
        }
        return phases[phases.length - 1];
    }

    public int into(int tick) {
        Phase phase = phaseAt(tick);
        return Math.max(0, Math.min(phase.ticks() - 1, tick - phase.start()));
    }

    public int total() {
        return total;
    }

    public Phase[] phases() {
        return Arrays.copyOf(phases, phases.length);
    }
}
