package com.efkrdnz.magical.magic.primordial.shape;

/**
 * Undertow's channels: where the ground turns to water. A labyrinth drawn by the contour lines of two
 * octaves of value noise - the line where the field crosses its middle winds, branches and closes on
 * itself like a reaction-diffusion pattern, at a fraction of the cost and the same on every machine -
 * plus a pit at the heart, where it starts. A channel opens when the front running out from the heart
 * reaches it, its middle line first and its banks up to {@link #WIDEN} ticks later, so the channels
 * are seen to spread and widen. Pure: seeded from the cast's angle, read by the plan, the law and the
 * renderer alike.
 */
public final class DeepChannels {
    private static final double SCALE = 1.0D / 24.0D;
    /** Half the band round the middle line that is open, in field units: about four blocks across. */
    public static final double WIDTH = 0.065D;
    public static final int WIDEN = 40;
    /** The pit at the heart, always open. */
    public static final double HEART = 6.0D;
    /** The share of the law the front takes to reach the rim. */
    private static final double REACH_SHARE = 0.55D;

    private final double radius;
    private final int seed;

    DeepChannels(double radius, double angle) {
        this.radius = radius;
        this.seed = (int) (Double.doubleToLongBits(angle) ^ (Double.doubleToLongBits(angle) >>> 32));
    }

    public double radius() {
        return radius;
    }

    /** How far the field at a column's middle is from its middle line; open under {@link #WIDTH}. */
    public double band(int x, int z) {
        double px = (x + 0.5D) * SCALE;
        double pz = (z + 0.5D) * SCALE;
        double f = 0.7D * noise(px, pz, seed) + 0.3D * noise(px * 2.3D + 17.0D, pz * 2.3D - 9.0D, seed ^ 0x5BD1E995);
        return Math.abs(f - 0.5D);
    }

    /** Whether a column is part of the labyrinth at all. */
    public boolean channel(int x, int z) {
        double d = Math.hypot(x + 0.5D, z + 0.5D);
        return d <= radius && (d < HEART || band(x, z) < WIDTH);
    }

    /** How far out the opening front has run. */
    public double front(double t, int length) {
        double x = DeepShape.clamp(t / (length * REACH_SHARE));
        return radius * (1.0D - (1.0D - x) * (1.0D - x));
    }

    /** The tick the front reaches {@code d}: the inverse of {@link #front}. */
    public int frontDue(double d, int length) {
        double f = DeepShape.clamp(d / radius);
        return (int) Math.ceil((1.0D - Math.sqrt(1.0D - f)) * length * REACH_SHARE);
    }

    /** The tick a column opens, or -1 if it never does: its middle line first, its banks after. */
    public int due(int x, int z, int length) {
        if (!channel(x, z)) {
            return -1;
        }
        double d = Math.hypot(x + 0.5D, z + 0.5D);
        double share = d < HEART ? 0.0D : band(x, z) / WIDTH;
        return frontDue(d, length) + (int) (share * WIDEN);
    }

    public boolean open(int x, int z, double t, int length) {
        int due = due(x, z, length);
        return due >= 0 && t >= due;
    }

    private static double noise(double x, double z, int seed) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double ux = fx * fx * (3.0D - 2.0D * fx);
        double uz = fz * fz * (3.0D - 2.0D * fz);
        double a = hash(ix, iz, seed);
        double b = hash(ix + 1, iz, seed);
        double c = hash(ix, iz + 1, seed);
        double e = hash(ix + 1, iz + 1, seed);
        double near = a + (b - a) * ux;
        double far = c + (e - c) * ux;
        return near + (far - near) * uz;
    }

    private static double hash(int x, int z, int seed) {
        int h = x * 0x27D4EB2D ^ z * 0x165667B1 ^ seed * 0x5BD1E995;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        h *= 0xC2B2AE35;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }
}
