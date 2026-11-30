package com.efkrdnz.magical.boss.lacuna;

/**
 * How a globe ends when its Lacuna falls: the wall cracks for {@link #CRACK} ticks, then everyone
 * grows back whole over {@link #GROW} ticks while still in the room - which is big enough for a whole
 * body - and only then is the ground given back. Pure, pinned by {@code BreathTest}.
 */
public final class Ending {

    public static final int CRACK = 20;
    public static final int GROW = 40;
    public static final int LENGTH = CRACK + GROW;
    /**
     * How near the shell a body may grow, in blocks: one nearer is moved toward the middle first,
     * or a whole body grows into the wall.
     */
    public static final double WALL_CLEARANCE = 2.0;

    private Ending() {}

    /** How cracked the wall is, 0 whole to 1 shattered. */
    public static double crack(int age) {
        if (age <= 0) {
            return 0.0;
        }
        return Math.min(1.0, age / (double) CRACK);
    }

    /** The factor everyone is at {@code age} ticks into the ending, from {@code from} to whole. */
    public static double factorAt(double from, int age) {
        if (age <= CRACK) {
            return from;
        }
        double t = Breath.smooth((age - CRACK) / (double) GROW);
        return from * Math.pow(Diminution.WHOLE / from, t);
    }

    public static boolean done(int age) {
        return age >= LENGTH;
    }
}
