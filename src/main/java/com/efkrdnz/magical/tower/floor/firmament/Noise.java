package com.efkrdnz.magical.tower.floor.firmament;

import com.efkrdnz.magical.tower.floor.Hash;

/**
 * Seeded 2D gradient noise on {@link Hash}, with fractal sums and ridges. Each {@code salt} is its
 * own independent field. Values are in [-1, 1].
 */
public final class Noise {
    private static final double D = Math.sqrt(0.5);
    private static final double[] GX = {1, -1, 0, 0, D, -D, D, -D};
    private static final double[] GZ = {0, 0, 1, -1, D, D, -D, -D};
    private final long seed;

    public Noise(long seed) {
        this.seed = seed;
    }

    public long seed() {
        return seed;
    }

    public double grad(double x, double z, long salt) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double fx = x - x0;
        double fz = z - z0;
        double u = fade(fx);
        double v = fade(fz);
        double n00 = corner(x0, z0, fx, fz, salt);
        double n10 = corner(x0 + 1, z0, fx - 1, fz, salt);
        double n01 = corner(x0, z0 + 1, fx, fz - 1, salt);
        double n11 = corner(x0 + 1, z0 + 1, fx - 1, fz - 1, salt);
        double value = lerp(v, lerp(u, n00, n10), lerp(u, n01, n11)) * 1.42;
        return Math.max(-1.0, Math.min(1.0, value));
    }

    /** Octaves of {@link #grad}, each half as strong and about twice as fine. */
    public double fbm(double x, double z, int octaves, long salt) {
        double sum = 0;
        double amp = 1;
        double norm = 0;
        double f = 1;
        for (int i = 0; i < octaves; i++) {
            sum += amp * grad(x * f, z * f, salt + i * 7919L);
            norm += amp;
            amp *= 0.5;
            f *= 2.03;
        }
        return sum / norm;
    }

    /** 1 along the noise's zero lines, falling to 0 away from them. */
    public double ridged(double x, double z, long salt) {
        return 1.0 - Math.abs(grad(x, z, salt));
    }

    /** {@link #fbm} mapped to [0, 1]. */
    public double unit(double x, double z, int octaves, long salt) {
        return 0.5 + 0.5 * fbm(x, z, octaves, salt);
    }

    private double corner(int ix, int iz, double fx, double fz, long salt) {
        int g = (int) (Hash.of(seed, ix, iz, salt) & 7);
        return GX[g] * fx + GZ[g] * fz;
    }

    public static double smooth(double edge0, double edge1, double value) {
        double t = clamp01((value - edge0) / (edge1 - edge0));
        return t * t * (3 - 2 * t);
    }

    public static double clamp01(double value) {
        return value < 0 ? 0 : value > 1 ? 1 : value;
    }

    public static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }
}
