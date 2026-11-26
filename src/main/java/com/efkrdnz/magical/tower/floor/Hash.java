package com.efkrdnz.magical.tower.floor;

/**
 * The floors' only source of variety: a seeded integer hash (SplitMix64's finaliser). A world
 * is the same on every visit and on every machine, and nothing here holds a random generator whose
 * answer would depend on the order chunks were asked for.
 */
public final class Hash {
    private Hash() {}

    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static long of(long seed, long a, long b, long salt) {
        return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L ^ mix(b * 0xC2B2AE3D27D4EB4FL ^ mix(salt))));
    }

    /** A value in [0, 1) for these coordinates. */
    public static double unit(long seed, long a, long b, long salt) {
        return (of(seed, a, b, salt) >>> 11) * 0x1.0p-53;
    }

    /** An int in [0, bound) for these coordinates. */
    public static int below(long seed, long a, long b, long salt, int bound) {
        return (int) Math.floorMod(of(seed, a, b, salt), (long) bound);
    }
}
