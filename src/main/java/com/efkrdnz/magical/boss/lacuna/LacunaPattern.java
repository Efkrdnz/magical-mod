package com.efkrdnz.magical.boss.lacuna;

import java.util.List;

/**
 * What the Lacuna does next. Three phases by its health, each a fixed rotation of moves, so the
 * fight is learnable: the first is folds, a volley through the wall, a monolith and the two
 * breaths; the second opens a rift and pulls a golem through; the third throws a player's own spell
 * back at them. Between moves it casts from its own book. Pure, pinned by {@code LacunaPatternTest}.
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
        /** Arrows loosed through the wall from somewhere else. */
        VOLLEY,
        /** A pillar of stone dropped through the sky onto a player. */
        MONOLITH,
        /** Everything in the arena is drawn toward the Lacuna, then struck. */
        BREATHE_IN,
        /** Everything near the Lacuna is thrown away, and the floor folds where it lands. */
        BREATHE_OUT,
        /** A rift opens in the wall and a golem is pulled through it. */
        RIFT,
        /** A player's own last spell thrown back at them. */
        ECHO
    }

    private static final List<Move> FIRST = List.of(Move.FOLD, Move.VOLLEY, Move.FOLD, Move.MONOLITH,
            Move.BREATHE_IN, Move.FOLD, Move.VOLLEY, Move.BREATHE_OUT);
    private static final List<Move> SECOND = List.of(Move.FOLD, Move.RIFT, Move.VOLLEY, Move.MONOLITH,
            Move.BREATHE_IN, Move.FOLD, Move.MONOLITH, Move.BREATHE_OUT, Move.VOLLEY);
    private static final List<Move> THIRD = List.of(Move.ECHO, Move.FOLD, Move.MONOLITH, Move.BREATHE_IN,
            Move.VOLLEY, Move.ECHO, Move.RIFT, Move.FOLD, Move.BREATHE_OUT, Move.MONOLITH);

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
