package com.efkrdnz.magical.magic.kinesis;

import net.minecraft.world.phys.Vec3;

/**
 * The arithmetic of the Telekinesis hand: the spring a held thing hangs on, what counts as a flick,
 * how fast a throw leaves, what a collision costs and how the ground grows in the grip. Pure;
 * {@code HandMathTest} pins it.
 */
public final class HandMath {
    /** Pull toward the gaze a tick, and how much of the speed is shed a tick, for a thing of weight 1. */
    static final double STIFFNESS = 0.24D;
    static final double DAMPING = 0.48D;
    /** The fastest a held thing is carried, in blocks a tick. */
    public static final double MAX_CARRY = 2.5D;
    /** A step of the aim, in degrees a tick, above which letting go is a throw. */
    public static final float FLICK_DEGREES = 2.0F;
    /** Ticks of aim a throw is read off. */
    public static final int AIM_TICKS = 5;
    /** Below this lost speed (blocks a second) a collision hurts nobody. */
    public static final double SAFE_SPEED = 7.0D;
    public static final double DAMAGE_PER_SPEED = 0.4D;
    /** Past this much of the aim the ground stops growing in the grip. */
    public static final float GROWTH_STILL_DEGREES = 6.0F;
    /** Blocks a hand tears before the rest is an Uproot. */
    public static final int CLUMP = 27;
    public static final int MASS = 320;

    /** The share of its cap a throw leaves with before the swing is added. */
    private static final double THROW_PUSH = 0.75D;
    private static final double[] THROW_CAP = {24.0D, 32.0D, 40.0D, 50.0D, 60.0D};
    private static final double[] MAX_SIZE = {2.5D, 64.0D, 64.0D, 64.0D, 64.0D};

    private HandMath() {}

    /** The velocity (blocks a tick) of a thing at {@code pos} one tick on, pulled toward {@code target}. */
    public static Vec3 spring(Vec3 pos, Vec3 vel, Vec3 target, double weight) {
        double w = Math.max(1.0D, weight);
        Vec3 next = vel.add(target.subtract(pos).scale(STIFFNESS / w)).subtract(vel.scale(DAMPING));
        return cap(next, MAX_CARRY);
    }

    /** How heavy a thing of this volume (in blocks) hangs, at this rung: 1 for a light one, more for a big one. */
    public static double weight(double volume, int rung) {
        double raw = 1.0D + 0.35D * (Math.log(1.0D + Math.max(0.0D, volume)) / Math.log(2.0D));
        return Math.max(1.0D, raw / KinesisLadder.force(rung));
    }

    /** The largest step of the aim, in degrees, over the given (yaw, pitch) samples. */
    public static float turn(Iterable<float[]> aims) {
        float most = 0.0F;
        float[] last = null;
        for (float[] aim : aims) {
            if (last != null) {
                most = Math.max(most, angle(last, aim));
            }
            last = aim;
        }
        return most;
    }

    /** How far apart two (yaw, pitch) aims are, in degrees, across due south too. */
    public static float angle(float[] from, float[] to) {
        float yaw = wrap(to[0] - from[0]);
        float pitch = to[1] - from[1];
        return (float) Math.sqrt(yaw * yaw + pitch * pitch);
    }

    static float wrap(float degrees) {
        float d = degrees % 360.0F;
        if (d >= 180.0F) {
            d -= 360.0F;
        }
        if (d < -180.0F) {
            d += 360.0F;
        }
        return d;
    }

    /** Blocks a second a throw tops out at. */
    public static double throwCap(int rung) {
        return THROW_CAP[rung(rung)];
    }

    /** The velocity (blocks a tick) a thrown thing leaves with: its own swing and a push along the look. */
    public static Vec3 thrown(Vec3 swing, Vec3 look, int rung, double speedScale) {
        double cap = throwCap(rung) * Math.max(0.1D, speedScale) / 20.0D;
        return cap(swing.add(look.scale(cap * THROW_PUSH)), cap);
    }

    /** What losing this much speed (blocks a second) costs the thing that lost it. */
    public static float impact(double lost, float scale) {
        return (float) Math.max(0.0D, (lost - SAFE_SPEED) * DAMAGE_PER_SPEED * scale);
    }

    /** The largest side a body may have to be taken at this rung. */
    public static double maxSize(int rung) {
        return MAX_SIZE[rung(rung)];
    }

    /** How many blocks have come loose after this many still ticks. */
    public static int grown(int rung, int stillTicks, boolean uprooting) {
        int r = rung(rung);
        if (r < 1) {
            return 0;
        }
        if (r == 1) {
            return 1;
        }
        int clump = Math.min(CLUMP, 1 + stillTicks * 3 / 2);
        if (r == 2 || !uprooting || clump < CLUMP) {
            return clump;
        }
        int past = stillTicks - CLUMP * 2 / 3;
        return Math.min(MASS, CLUMP + Math.max(0, past) * 8);
    }

    /** Where the {@code i}th of {@code n} held things hangs round the gaze, across and up, in blocks. */
    public static double[] slot(int i, int n, double spread) {
        if (n <= 1) {
            return new double[] {0.0D, 0.0D};
        }
        double radius = (0.9D + 0.28D * n) * spread;
        double angle = Math.PI * 2.0D * i / n;
        return new double[] {Math.cos(angle) * radius, Math.sin(angle) * radius * 0.7D};
    }

    private static Vec3 cap(Vec3 v, double cap) {
        double length = v.length();
        return length > cap ? v.scale(cap / length) : v;
    }

    private static int rung(int rung) {
        return Math.max(0, Math.min(KinesisLadder.RUNGS - 1, rung));
    }
}
