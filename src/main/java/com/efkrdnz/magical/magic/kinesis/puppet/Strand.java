package com.efkrdnz.magical.magic.kinesis.puppet;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The rules of one string: how long, who comes to whom, and what it does to whatever is at the end of it. Pure; {@code StrandTest} pins it. */
public final class Strand {
    /** To a hand. */
    public static final int FINGERS = 5;
    public static final double REACH = 32.0D;
    /** Ticks it is on its way, and that one which met nothing hangs in the air. */
    public static final int FLIES = 4;
    public static final int HANGS = 10;
    public static final double SHORTEST = 2.0D;
    public static final double LONGEST = 40.0D;
    /** Of the scroll. */
    public static final double NOTCH = 2.0D;
    /** The two ends of it are never farther from each other. */
    public static final double APART = 48.0D;
    public static final double HEALTH = 12.0D;
    /** What a blow with an edge does to one, whatever its strength. */
    public static final double EDGE = HEALTH * 0.5D;
    /** With more health than this a body is not brought to anybody: they go to it. */
    public static final double LIGHT = 100.0D;
    private static final double TAUT = 0.97D;
    private static final double SLOWS = 0.1D;
    private static final double PLAYERS_PACE = 0.25D;
    /** Blocks a tick that a string draws what it is in, and its wielder. */
    public static final double DRAWS = 0.95D;
    public static final double SWINGS = 1.25D;
    private static final double TAKES_UP = 0.5D;
    /** What the air takes off a body that flies freely, across and down, a tick; a swing gets most of it back. */
    private static final double DRAG = 0.91D;
    private static final double FALL_DRAG = 0.98D;
    private static final double KEEPS = 0.994D;
    private static final double FASTEST = 2.0D;
    private static final double FAN = Math.toRadians(8.5D);

    private Strand() {}

    /** What its length is measured from, both sides alike: the hands themselves move about. */
    public static Vec3 held(Vec3 feet, double height) {
        return feet.add(0.0D, height * 0.7D, 0.0D);
    }

    public static boolean isTaut(double far, double length) {
        return far >= length * TAUT;
    }

    /** What is left of the pace of a body with so many in it. */
    public static double pace(int strings, boolean isPlayer) {
        return Math.max(isPlayer ? PLAYERS_PACE : 0.0D, 1.0D - SLOWS * strings);
    }

    /** Whether a string in this brings its wielder to it, and not it to its wielder. */
    public static boolean drawsWielder(double health, boolean isBoss) {
        return isBoss || health > LIGHT;
    }

    /** As it is hooked. */
    public static double length(double far) {
        return Mth.clamp(far, SHORTEST, LONGEST);
    }

    /** Let out by so many notches, or reeled in. */
    public static double reeled(double length, int out) {
        return Mth.clamp(length + out * NOTCH, SHORTEST, LONGEST);
    }

    /**
     * The motion of something on a string, kept to it: free inside its length, brought up short at the end of it, and
     * drawn in, at most {@code most} a tick, where it has been made shorter than that.
     *
     * @param off from the other end of it
     */
    public static Vec3 kept(Vec3 motion, Vec3 off, double length, double most) {
        Vec3 next = off.add(motion);
        double far = off.length();
        double round = far > length ? Math.max(length, far - Math.min(most, (far - length) * TAKES_UP + 0.05D)) : length;
        return next.lengthSqr() <= round * round ? motion : next.scale(round / next.length()).subtract(off);
    }

    /** The motion of somebody who hangs from one, with what the air is about to take of it given back. */
    public static Vec3 swung(Vec3 motion) {
        Vec3 free = new Vec3(motion.x * KEEPS / DRAG, motion.y / FALL_DRAG, motion.z * KEEPS / DRAG);
        return free.lengthSqr() > FASTEST * FASTEST ? free.normalize().scale(Math.min(free.length(), Math.max(FASTEST, motion.length()))) : free;
    }

    /** The next finger to throw: the first with nothing on it, forefinger to thumb, or else the one that has had it longest. {@code since} is -1 for none. */
    public static int finger(long[] since) {
        int oldest = 0;
        for (int i = 0; i < since.length; i++) {
            if (since[i] < 0L) {
                return i;
            }
            oldest = since[i] < since[oldest] ? i : oldest;
        }
        return oldest;
    }

    /** Where one finger of five throws, the whole hand throwing at once. */
    public static Vec3 fanned(Vec3 look, Vec3 right, int finger, boolean rightHand) {
        // The thumb is on the inside of the hand, and so is its string.
        double from = (finger == FINGERS - 1 ? -2 : finger - 1) * FAN * (rightHand ? 1.0D : -1.0D);
        return look.scale(Math.cos(from)).add(right.scale(Math.sin(from))).normalize();
    }
}
