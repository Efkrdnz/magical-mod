package com.efkrdnz.magical.boss.lacuna;

/**
 * The Lacuna's breath: how small everything in its globe is, over the ticks of one breath. A breath
 * draws the factor from where the room rests to a target, holds it there, and lets it go back. The
 * factor moves geometrically - by the same share each tick, not the same amount - so halving and
 * doubling feel like the same size of change, and how fast it is moving is the telegraph: a slow
 * start, a rush in the middle, a settle at the end. Pure, pinned by {@code BreathTest}.
 */
public final class Breath {

    /** Where the room rests: a player an eighth of their size. */
    public static final double REST = Diminution.GLOBE;
    /** Breathing in: everyone halves again, the arena doubles and its attacks become mountains. */
    public static final double IN = Diminution.SMALLEST;
    /** Breathing out: everyone doubles, and the horizon rushes in. */
    public static final double OUT = 0.25;
    /** Ticks the factor takes to reach its target, holds there, and takes to come back. */
    public static final int DRAW = 60;
    public static final int HOLD = 100;
    public static final int RELEASE = 40;
    /** The whole of one breath. */
    public static final int LENGTH = DRAW + HOLD + RELEASE;

    private Breath() {}

    /** The factor {@code age} ticks into a breath from {@code rest} toward {@code target}. */
    public static double factorAt(double rest, double target, int age) {
        return rest * Math.pow(target / rest, reach(age));
    }

    /** How far along the way to the target the breath is, 0 at rest and 1 at the target. */
    public static double reach(int age) {
        if (age <= 0 || age >= LENGTH) {
            return 0.0;
        }
        if (age < DRAW) {
            return smooth(age / (double) DRAW);
        }
        if (age < DRAW + HOLD) {
            return 1.0;
        }
        return 1.0 - smooth((age - DRAW - HOLD) / (double) RELEASE);
    }

    /** Whether the breath is over at this age. */
    public static boolean done(int age) {
        return age >= LENGTH;
    }

    static double smooth(double t) {
        double x = Math.max(0.0, Math.min(1.0, t));
        return x * x * (3.0 - 2.0 * x);
    }
}
