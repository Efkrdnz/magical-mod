package com.efkrdnz.magical.magic.blast;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Which blocks a blast breaks, decided once at the bang and pure: rays from the centre, each
 * carrying the destruction and spending it on the air and on every block it passes as vanilla's
 * explosion does ({@code (resistance + 0.3) * 0.3} a step), so destruction is in the same units as
 * vanilla's explosion power and stone stops a weak blast where dirt would not.
 *
 * <p>Three things vanilla does not do. Each ray's strength and the furthest it may cut follow a
 * smooth function of its direction ({@link #lobe}), so neighbouring rays agree and the crater is a
 * ragged bowl: a per-ray hash cut a fan of one-block trenches wherever rays grazed a thin surface
 * layer, each ray its own slit. Each ray is also nudged off its grid line, so no trench lines up
 * with an axis. And the ray count grows with the reach, so a big blast does not leave combs of
 * untouched blocks between its rays at range. The result is sorted nearest first, so a budget that
 * breaks a slice a tick eats the crater outward.
 */
public final class BlastCrater {
    /** Vanilla's step along a ray, in blocks. */
    static final float STEP = 0.3F;
    /** What the air takes from a ray each step. */
    static final float AIR_COST = 0.225F;
    /** No crater reaches further than this, however strong. */
    public static final float MAX_REACH = 24.0F;
    private static final int MIN_GRID = 16;
    private static final int MAX_GRID = 40;

    /** What the world says about a cell. */
    public interface Ground {
        /** Blast resistance; negative for air or anything a blast passes freely; infinite for what it may never break. */
        float resistance(int x, int y, int z);
    }

    /** A cell to break. */
    public record Cell(int x, int y, int z) {}

    private BlastCrater() {}

    /** The bowl a destruction cuts in soft ground, before its lobes: TNT's 4 gives about three and a half blocks. */
    static float bowl(float destruction) {
        return 0.75F * destruction + 0.5F;
    }

    /** The furthest any cell of the crater can be from the centre: its outer bound. */
    public static float reach(float destruction) {
        if (destruction <= 0.0F) {
            return 0.0F;
        }
        return Math.min(MAX_REACH, bowl(destruction) * 1.2F);
    }

    /**
     * A smooth function of direction, 0..1: three hashed waves over the sphere, so it varies a few
     * times round a crater and never from one ray to the next.
     */
    static float lobe(int seed, double dx, double dy, double dz) {
        double sum = 0.0D;
        double weights = 0.0D;
        for (int n = 0; n < 3; n++) {
            float a = unit(seed, n, 71, 3) * (float) (Math.PI * 2.0D);
            float y = unit(seed, n, 73, 5) * 2.0F - 1.0F;
            double flat = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
            double along = dx * Math.cos(a) * flat + dy * y + dz * Math.sin(a) * flat;
            double frequency = 2.5D + 2.0D * unit(seed, n, 79, 7);
            double phase = unit(seed, n, 83, 11) * Math.PI * 2.0D;
            double weight = 1.0D / (n + 1);
            sum += weight * Math.cos(frequency * along + phase);
            weights += weight;
        }
        return (float) (0.5D + 0.5D * sum / weights);
    }

    public static List<Cell> plan(double cx, double cy, double cz, float destruction, int seed, Ground ground) {
        if (destruction <= 0.0F) {
            return List.of();
        }
        float reach = reach(destruction);
        float bowl = bowl(destruction);
        int grid = Math.max(MIN_GRID, Math.min(MAX_GRID, (int) Math.ceil(reach * 2.0F)));
        Set<Long> seen = new HashSet<>();
        List<Cell> out = new ArrayList<>();
        int last = grid - 1;
        for (int i = 0; i < grid; i++) {
            for (int j = 0; j < grid; j++) {
                for (int k = 0; k < grid; k++) {
                    if (i != 0 && i != last && j != 0 && j != last && k != 0 && k != last) {
                        continue;
                    }
                    double cell = 1.0D / last;
                    double dx = i / (double) last * 2.0D - 1.0D + (unit(seed, i, j, k) - 0.5D) * cell;
                    double dy = j / (double) last * 2.0D - 1.0D + (unit(seed, j, k, i) - 0.5D) * cell;
                    double dz = k / (double) last * 2.0D - 1.0D + (unit(seed, k, i, j) - 0.5D) * cell;
                    double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    dx /= length;
                    dy /= length;
                    dz /= length;
                    float shape = lobe(seed, dx, dy, dz);
                    float strength = destruction * (0.75F + 0.5F * shape);
                    float cap = Math.min(reach, bowl * (0.8F + 0.4F * shape));
                    march(cx, cy, cz, dx, dy, dz, strength, cap, ground, seen, out);
                }
            }
        }
        out.sort(Comparator.comparingDouble(cell -> distanceSqr(cell, cx, cy, cz)));
        return out;
    }

    private static void march(double cx, double cy, double cz, double dx, double dy, double dz, float strength, float reach,
                              Ground ground, Set<Long> seen, List<Cell> out) {
        double x = cx;
        double y = cy;
        double z = cz;
        float left = strength;
        double travelled = 0.0D;
        while (left > 0.0F && travelled <= reach) {
            int bx = floor(x);
            int by = floor(y);
            int bz = floor(z);
            float resistance = ground.resistance(bx, by, bz);
            if (Float.isInfinite(resistance)) {
                return;
            }
            if (resistance >= 0.0F) {
                left -= (resistance + 0.3F) * 0.3F;
                if (left > 0.0F && seen.add(key(bx, by, bz))) {
                    out.add(new Cell(bx, by, bz));
                }
            }
            x += dx * STEP;
            y += dy * STEP;
            z += dz * STEP;
            travelled += STEP;
            left -= AIR_COST;
        }
    }

    private static double distanceSqr(Cell cell, double cx, double cy, double cz) {
        double dx = cell.x() + 0.5D - cx;
        double dy = cell.y() + 0.5D - cy;
        double dz = cell.z() + 0.5D - cz;
        return dx * dx + dy * dy + dz * dz;
    }

    private static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    /** A hash of a ray, 0..1: the same blast always cuts the same crater. */
    public static float unit(int seed, int i, int j, int k) {
        int h = seed * 0x27D4EB2D ^ i * 0x165667B1 ^ j * 0x61C88647 ^ k * 0x9E3779B9;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h >>> 8) / (float) (1 << 24);
    }
}
