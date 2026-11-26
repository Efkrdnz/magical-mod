package com.efkrdnz.magical.magic.kinesis;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads the presses of the two hands as blows. Sides are {@link HandPair#LEFT} and {@link
 * HandPair#RIGHT}; a press that comes later than {@link #WINDOW} ticks after the last begins again, and
 * so does one after a finisher. Both hands at once is the caller's to see. Pure and immutable.
 */
public record HandCombo(List<Integer> sides, long last) {
    public static final int WINDOW = 14;
    public static final HandCombo NOTHING = new HandCombo(List.of(), Long.MIN_VALUE / 2);

    /** A blow, and the combo after it. */
    public record Read(Strike strike, HandCombo next) {}

    public HandCombo {
        sides = List.copyOf(sides);
    }

    /** One side, then the other, then the first: an uppercut. One twice, then the other: a sweep. */
    public Read press(int side, long now, boolean lunging) {
        List<Integer> run = new ArrayList<>(now - last <= WINDOW ? sides : List.of());
        run.add(side);
        int n = run.size();
        if (n >= 3 && !lunging) {
            int first = run.get(n - 3);
            int second = run.get(n - 2);
            if (first == side && second != side) {
                return new Read(Strike.UPPERCUT, NOTHING);
            }
            if (first == second && first != side) {
                return new Read(Strike.SWEEP, NOTHING);
            }
        }
        return new Read(lunging ? Strike.LUNGE : Strike.PUNCH, new HandCombo(run.subList(Math.max(0, n - 2), n), now));
    }
}
