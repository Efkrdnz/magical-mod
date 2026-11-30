package com.efkrdnz.magical.boss.lacuna;

import java.util.List;

/**
 * What the Lacuna does next. Three phases by its health, each a fixed rotation of moves, so the
 * fight is learnable: the first is folds, a volley through the wall, a monolith and the two
 * breaths; the second lets a whole-sized creature in; the third un-scales a player's own spell.
 * Pure, pinned by {@code BreathTest}.
 */
public final class LacunaPattern {

    public enum Phase {
        FIRST(70), SECOND(55), THIRD(45);

        private final int gap;

        Phase(int gap) {
            this.gap = gap;
        }

        /** Ticks between two moves. */
        public int gap() {
            return gap;
        }

        public static Phase of(double healthShare) {
            if (healthShare > 2.0 / 3.0) {
                return FIRST;
            }
            return healthShare > 1.0 / 3.0 ? SECOND : THIRD;
        }
    }

    public enum Move {
        /** A fold of space where a player stands, after a ring warns of it. */
        FOLD,
        /** Real arrows through the wall: ballista bolts. */
        VOLLEY,
        /** A real block dropped in: a monolith. */
        MONOLITH,
        /** Everyone shrinks to a sixteenth. */
        BREATHE_IN,
        /** Everyone grows to a quarter. */
        BREATHE_OUT,
        /** A whole-sized creature let in: a kaiju. */
        KAIJU,
        /** A player's own last spell cast back at its true size. */
        UNSCALE
    }

    private static final List<Move> FIRST = List.of(Move.FOLD, Move.VOLLEY, Move.FOLD, Move.MONOLITH,
            Move.BREATHE_IN, Move.FOLD, Move.VOLLEY, Move.BREATHE_OUT);
    private static final List<Move> SECOND = List.of(Move.FOLD, Move.KAIJU, Move.VOLLEY, Move.MONOLITH,
            Move.BREATHE_IN, Move.FOLD, Move.MONOLITH, Move.BREATHE_OUT, Move.VOLLEY);
    private static final List<Move> THIRD = List.of(Move.UNSCALE, Move.FOLD, Move.MONOLITH, Move.BREATHE_IN,
            Move.VOLLEY, Move.UNSCALE, Move.KAIJU, Move.FOLD, Move.BREATHE_OUT, Move.MONOLITH);

    private LacunaPattern() {}

    public static List<Move> rotation(Phase phase) {
        return switch (phase) {
            case FIRST -> FIRST;
            case SECOND -> SECOND;
            case THIRD -> THIRD;
        };
    }

    /** The move at this place in the phase's rotation. */
    public static Move at(Phase phase, int index) {
        List<Move> rotation = rotation(phase);
        return rotation.get(Math.floorMod(index, rotation.size()));
    }
}
