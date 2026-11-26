package com.efkrdnz.magical.magic.kinesis.puppet;

import net.minecraft.world.phys.Vec3;

/**
 * The numbers of working a body on its strings, of hanging it and of tying it: what the second phase of the
 * Puppeteer adds to the strings of {@link Strand}. Pure; {@code PuppetryTest} pins it.
 */
public final class Puppetry {
    /** A button kept down this long on a hand with a body strung works it. */
    public static final int WORK_AFTER = 10;
    /** Of its own pace, which a puppet is walked at. */
    public static final double WORK_PACE = 1.6D;
    /** Of the pace of an ordinary body, at the least, for one that has none of its own to speak of. */
    public static final double LEAST_PACE = 0.12D;
    /** How far from a puppet what it turns on may be. */
    public static final double FIGHTS = 6.0D;
    /** How much harder than its own a puppet's blow is. */
    public static final double BLOW = 1.5D;
    /** Ticks between one blow of a puppet and the next. */
    public static final int BLOWS_EVERY = 20;
    /** Let go of, it hangs this long, and then it is its own again. */
    public static final int HANGS = 20;
    /** A player is a puppet so long, and then not again for so long. */
    public static final int PLAYER_TICKS = 40;
    public static final int PLAYER_AGAIN = 200;
    /** What is heavier than this is not worked. */
    public static final double MOST_HEALTH = 200.0D;

    /** A jerk: snatched up so far, thrown down for so much, and so long about it. */
    public static final double JERK_UP = 3.0D;
    public static final float JERK_DAMAGE = 12.0F;
    public static final int JERK_TICKS = 9;
    /** When in a jerk it is thrown down. */
    public static final int JERK_DOWN = 5;

    /** How far up a hang looks for a ceiling, and how high its hand is when there is none. */
    public static final double HANG_REACH = 24.0D;
    public static final double AIR_HAND = 8.0D;
    /** How long an enemy hangs, and a player. */
    public static final int HANG_TICKS = 200;
    public static final int HANG_PLAYER = 40;
    /** A sentry: how long, how many, and how far from where it hangs it fights. */
    public static final int SENTRY_TICKS = 600;
    public static final int SENTRIES = 3;
    public static final double SENTRY_REACH = 10.0D;
    /** A hung boulder waits this long, and drops on what comes this near under it. */
    public static final int BOULDER_WAITS = 600;
    public static final double UNDER = 1.2D;
    /** How far a knot reaches, how long one holds, and how many a wielder has. */
    public static final double KNOT_REACH = 24.0D;
    public static final int KNOT_TICKS = 400;
    public static final int KNOT_PLAYER = 60;
    public static final int KNOTS = 8;
    /** Between two bodies the slack is taken up at so much of what is over. */
    public static final double DRAGS = 0.35D;
    /** A hanging body turns so many degrees a tick. */
    public static final float TURNS = 3.0F;

    private Puppetry() {}

    /** A blow for a body that has no attack of its own: it is swung at the other. */
    public static float swung(double health) {
        return (float) (4.0D + 0.5D * Math.cbrt(Math.max(0.0D, health)));
    }

    /** Whether a body may be worked at all, by its health and by what it is. */
    public static boolean workable(double health, boolean isRefused) {
        return !isRefused && health <= MOST_HEALTH;
    }

    /**
     * Where a puppet walks a tick, flat: toward {@code to} at its pace, never past it.
     *
     * @param pace blocks a tick it would walk on its own
     */
    public static Vec3 walk(Vec3 from, Vec3 to, double pace) {
        Vec3 flat = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        double length = flat.length();
        double step = Math.max(LEAST_PACE, pace) * WORK_PACE;
        if (length < 1.0E-3D) {
            return Vec3.ZERO;
        }
        return flat.scale(Math.min(step, length) / length);
    }

    /** How high a jerk has it, 0 to {@link #JERK_UP} and down again, {@code age} ticks in. */
    public static double jerked(int age) {
        if (age <= 0) {
            return 0.0D;
        }
        if (age < JERK_DOWN) {
            double u = age / (double) JERK_DOWN;
            return JERK_UP * (1.0D - (1.0D - u) * (1.0D - u));
        }
        double u = Math.min(1.0D, (age - JERK_DOWN) / (double) (JERK_TICKS - JERK_DOWN));
        return JERK_UP * (1.0D - u * u);
    }

    /**
     * Two bodies on one string: how far the first is drawn toward the other a tick, the lighter more. Nothing
     * while it is slack.
     */
    public static Vec3 drag(Vec3 one, Vec3 other, double length, double oneHealth, double otherHealth) {
        Vec3 off = other.subtract(one);
        double over = off.length() - length;
        if (over <= 0.0D) {
            return Vec3.ZERO;
        }
        return off.normalize().scale(over * DRAGS * share(oneHealth, otherHealth));
    }

    /** How much of the slack the first of two bodies takes up: the lighter, the more. */
    public static double share(double oneHealth, double otherHealth) {
        double one = Math.max(1.0D, oneHealth);
        double other = Math.max(1.0D, otherHealth);
        return other / (one + other);
    }

    /** How long something hangs: a player less. */
    public static int hangs(boolean isPlayer) {
        return isPlayer ? HANG_PLAYER : HANG_TICKS;
    }

    /** How long a knot holds: on a player less. */
    public static int knotted(boolean isPlayer) {
        return isPlayer ? KNOT_PLAYER : KNOT_TICKS;
    }
}
