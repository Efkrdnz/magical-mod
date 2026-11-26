package com.efkrdnz.magical.magic.kinesis.sound;

/** A sound between two palms: every time it comes back it is louder, and it comes back sooner. Pure; {@code FeedbackTest} pins it. */
public final class Feedback {
    /** Ticks the hands take to draw apart: let go of by then is only a clap. */
    public static final int APART = 6;
    public static final int FULL = 100;
    public static final int BREAKS = 140;
    private static final double SLOWEST = 10.0D;
    private static final double FASTEST = 2.0D;

    private Feedback() {}

    /** 0 to 1, {@code ticks} since it began to ring. */
    public static float charge(double ticks) {
        return (float) Math.max(0.0D, Math.min(1.0D, ticks / FULL));
    }

    /** 0 until it is full, 1 as it breaks. */
    public static float strain(double ticks) {
        return (float) Math.max(0.0D, Math.min(1.0D, (ticks - FULL) / (BREAKS - FULL)));
    }

    /** How many times it has crossed, and how far it is on its way across: left to right on the even ones. */
    public static double crossed(double ticks) {
        double t = Math.max(0.0D, Math.min(FULL, ticks));
        // Ticks a crossing fall evenly from the slowest to the fastest, so the crossings are the integral of one over that.
        double fall = (SLOWEST - FASTEST) / FULL;
        double at = -Math.log((SLOWEST - fall * t) / SLOWEST) / fall;
        return at + Math.max(0.0D, ticks - FULL) / FASTEST;
    }

    /** It strikes a palm on this tick. */
    public static boolean strikes(int ticks) {
        return ticks > 0 && Math.floor(crossed(ticks)) > Math.floor(crossed(ticks - 1));
    }

    /** Where between the palms it is: -1 the left one, 1 the right one. */
    public static double across(double ticks) {
        double at = crossed(ticks);
        double part = at - Math.floor(at);
        return (Math.floorMod((long) Math.floor(at), 2L) == 0L ? 1.0D : -1.0D) * (part * 2.0D - 1.0D);
    }

    /** What its sound is played at. */
    public static float pitch(double ticks) {
        return 0.6F + charge(ticks) + 0.4F * strain(ticks);
    }
}
