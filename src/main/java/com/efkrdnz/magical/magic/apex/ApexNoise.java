package com.efkrdnz.magical.magic.apex;

/**
 * The patchiness of a scorched or frozen edge: a deterministic hash for each roll and smooth 2D value
 * noise at {@link #FREQUENCY} for the heat itself, so a front breaks into tongues and islands rather
 * than a clean circle, and every rerun agrees on which block went.
 */
public final class ApexNoise {
    public static final double FREQUENCY = 1.0D / 14.0D;
    /** A blob's size and its rough edge: a second, finer octave carrying this share. */
    public static final double BLOB_SIZE = 9.0D;
    public static final double BLOB_FINE = 4.0D;
    public static final double BLOB_FINE_SHARE = 0.35D;
    private static final long BLOB_SALT = 0xB10BL;
    private static final long FINE_SALT = 0xF1EL;
    private static final long STREAK_SALT = 0x6006EL;

    private ApexNoise() {}

    /** A roll in [0, 1) for one cell and one seed. */
    public static double roll(int x, int y, int z, long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= x * 0xC2B2AE3D27D4EB4FL;
        h = Long.rotateLeft(h, 31) * 0x165667B19E3779F9L;
        h ^= y * 0x27D4EB2F165667C5L;
        h = Long.rotateLeft(h, 27) * 0x9E3779B97F4A7C15L;
        h ^= z * 0xD6E8FEB86659FD93L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Smooth value noise in [0, 1] over the column grid. */
    public static double value(int x, int z, long seed) {
        return value(x * FREQUENCY, z * FREQUENCY, seed, 0);
    }

    /**
     * Smooth value noise in [0, 1] at a point of the noise's own lattice; with {@code period} above
     * zero the first axis wraps at it, so an angle can be fed in and meet itself.
     */
    public static double value(double fx, double fz, long seed, int period) {
        int x0 = (int) Math.floor(fx);
        int z0 = (int) Math.floor(fz);
        double tx = smooth(fx - x0);
        double tz = smooth(fz - z0);
        int xa = period > 0 ? Math.floorMod(x0, period) : x0;
        int xb = period > 0 ? Math.floorMod(x0 + 1, period) : x0 + 1;
        double a = roll(xa, 0, z0, seed);
        double b = roll(xb, 0, z0, seed);
        double c = roll(xa, 0, z0 + 1, seed);
        double d = roll(xb, 0, z0 + 1, seed);
        double top = a + (b - a) * tx;
        double bottom = c + (d - c) * tx;
        return top + (bottom - top) * tz;
    }

    /**
     * Blobs about {@link #BLOB_SIZE} across with rough edges, in [0, 1]: what is under a threshold is
     * a set of connected patches covering more of the ground the higher the threshold.
     */
    public static double blob(int x, int z, long seed) {
        return (1.0D - BLOB_FINE_SHARE) * value(x / BLOB_SIZE, z / BLOB_SIZE, seed ^ BLOB_SALT, 0)
                + BLOB_FINE_SHARE * value(x / BLOB_FINE, z / BLOB_FINE, seed ^ FINE_SALT, 0);
    }

    /**
     * Streaks that point at the origin, in [0, 1]: noise over the bearing ({@code cells} round) and
     * the distance ({@code length} blocks a cell), so what rises past a high edge is a groove narrow
     * across and long along its bearing, narrowing as it nears the origin.
     */
    public static double streak(int dx, int dz, long seed, int cells, double length) {
        double turn = Math.atan2(dz, dx) / (2.0D * Math.PI) + 0.5D;
        return value(turn * cells, Math.sqrt((double) dx * dx + (double) dz * dz) / length, seed ^ STREAK_SALT, cells);
    }

    /** An amount broken by the noise: between 0.55x and 1.45x of itself, clamped to [0, 1]. */
    public static double patchy(double amount, int x, int z, long seed) {
        return ApexScale.clamp(amount * (0.55D + 0.9D * value(x, z, seed)), 0.0D, 1.0D);
    }

    private static double smooth(double t) {
        return t * t * (3.0D - 2.0D * t);
    }
}
