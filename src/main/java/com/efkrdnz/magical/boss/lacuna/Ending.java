package com.efkrdnz.magical.boss.lacuna;

/**
 * How an arena ends when its Lacuna falls: the wall cracks for {@link #LENGTH} ticks and breaks, and
 * the ground comes back. Pure, pinned by {@code LacunaPatternTest}.
 */
public final class Ending {

    public static final int LENGTH = 40;

    private Ending() {}

    /** How cracked the wall is, 0 whole to 1 breaking. */
    public static double crack(int age) {
        if (age <= 0) {
            return 0.0;
        }
        return Math.min(1.0, age / (double) LENGTH);
    }

    public static boolean done(int age) {
        return age >= LENGTH;
    }
}
