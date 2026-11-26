package com.efkrdnz.magical.tower.floor.firmament;

import com.efkrdnz.magical.tower.floor.Hash;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rivers and their upfalls. A river rises near the middle of a level island and winds out to its
 * brink. It does not fall: where it reaches the edge it turns and pours upward, a column of
 * glowing water hundreds of blocks high, the upfall, which a player can ride.
 *
 * <p>The water lies flat: a river's level sits three blocks under the lowest ground along its
 * course, and the ground beside it is lowered into banks so the water is held on every side.
 */
public final class Rivers {
    /** A river is cut no deeper than this below the land it crosses. */
    private static final int MAX_GORGE = 75;
    private static final int POINTS = 13;
    private static final double REACH = 190.0;
    private static final double UPFALL_RADIUS = 2.6;
    private static final long SALT = 61;

    private final long seed;
    private final Fragments fragments;
    private final FirmamentTerrain terrain;
    private final ConcurrentHashMap<Long, List<River>> cells = new ConcurrentHashMap<>();

    /** A river's course, from its spring to its upfall, with its water level and the upfall's top. */
    public record River(long cell, double[] xs, double[] zs, int level, int upfallTop) {
        public double upfallX() {
            return xs[xs.length - 1];
        }

        public double upfallZ() {
            return zs[zs.length - 1];
        }
    }

    /** How near a column lies to a river: across its course, how far along it, and from its upfall. */
    public record Probe(double distance, double along, double upfall) {
        public double halfWidth() {
            return 1.6 + 2.2 * along;
        }

        public boolean inChannel() {
            return distance < halfWidth();
        }

        public boolean inUpfall() {
            return upfall < UPFALL_RADIUS;
        }
    }

    public Rivers(long seed, Fragments fragments, FirmamentTerrain terrain) {
        this.seed = seed;
        this.fragments = fragments;
        this.terrain = terrain;
    }

    public List<River> near(int minX, int minZ) {
        List<River> found = new ArrayList<>();
        int i0 = Math.floorDiv(minX, Fragments.CELL);
        int j0 = Math.floorDiv(minZ, Fragments.CELL);
        for (int di = -2; di <= 2; di++) {
            for (int dj = -2; dj <= 2; dj++) {
                found.addAll(of(i0 + di, j0 + dj));
            }
        }
        return found;
    }

    /** The river of one cell, if it has one. */
    public List<River> of(int i, int j) {
        return cells.computeIfAbsent(Fragments.key(i, j), k -> makeCell(i, j));
    }

    private List<River> makeCell(int i, int j) {
        Fragments.Body body = fragments.body(i, j);
        long key = body.key();
        if (body.absent() || Hash.unit(seed, i, j, SALT) > 0.3 || body.tilt() > 0.1 || body.rim() > 0.05) {
            return List.of();
        }
        double sx = body.x() + 20 * (Hash.unit(seed, i, j, SALT + 1) - 0.5);
        double sz = body.z() + 20 * (Hash.unit(seed, i, j, SALT + 2) - 0.5);
        double heading = Hash.unit(seed, i, j, SALT + 3) * Math.PI * 2;
        double phase = Hash.unit(seed, i, j, SALT + 4) * Math.PI * 2;
        double end = -1;
        for (double t = 0; t <= REACH; t += 3) {
            double x = courseX(sx, heading, phase, t);
            double z = courseZ(sz, heading, phase, t);
            Fragments.Ground ground = fragments.at(x, z);
            if (!ground.land() || ground.body() != body) {
                return List.of();
            }
            if (ground.edge() < 9) {
                end = t;
                break;
            }
        }
        if (end < 30) {
            return List.of();
        }
        double[] xs = new double[POINTS];
        double[] zs = new double[POINTS];
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        int bottom = Integer.MIN_VALUE;
        for (int k = 0; k < POINTS; k++) {
            double t = end * k / (POINTS - 1);
            xs[k] = courseX(sx, heading, phase, t);
            zs[k] = courseZ(sz, heading, phase, t);
            FirmamentTerrain.Land land = terrain.land((int) Math.floor(xs[k]), (int) Math.floor(zs[k]));
            if (land == null) {
                return List.of();
            }
            lowest = Math.min(lowest, land.top());
            highest = Math.max(highest, land.top());
            bottom = Math.max(bottom, land.bottom());
        }
        int level = lowest - 3;
        if (highest - level > MAX_GORGE || level - 4 <= bottom) {
            return List.of();
        }
        int rise = 160 + (int) (360 * Hash.unit(seed, i, j, SALT + 5));
        int top = Math.min(Firmament.UPFALL_CEILING, level + rise);
        return List.of(new River(key, xs, zs, level, top));
    }

    private static double courseX(double sx, double heading, double phase, double t) {
        return sx + t * Math.cos(heading) - meander(phase, t) * Math.sin(heading);
    }

    private static double courseZ(double sz, double heading, double phase, double t) {
        return sz + t * Math.sin(heading) + meander(phase, t) * Math.cos(heading);
    }

    private static double meander(double phase, double t) {
        return 12.0 * Math.sin(t / 38.0 + phase) * Math.min(1.0, t / 30.0);
    }

    /** Where the column at (x, z) lies against this river, or null if well clear of it. */
    public static Probe probe(River river, double x, double z) {
        double[] xs = river.xs();
        double[] zs = river.zs();
        double best = Double.MAX_VALUE;
        double along = 0;
        int segments = xs.length - 1;
        for (int k = 0; k < segments; k++) {
            double dx = xs[k + 1] - xs[k];
            double dz = zs[k + 1] - zs[k];
            double len2 = dx * dx + dz * dz;
            double t = len2 == 0 ? 0 : ((x - xs[k]) * dx + (z - zs[k]) * dz) / len2;
            t = Math.max(0, Math.min(1, t));
            double ex = xs[k] + dx * t - x;
            double ez = zs[k] + dz * t - z;
            double d = ex * ex + ez * ez;
            if (d < best) {
                best = d;
                along = (k + t) / segments;
            }
        }
        double distance = Math.sqrt(best);
        if (distance > 16) {
            return null;
        }
        return new Probe(distance, along, Math.hypot(x - river.upfallX(), z - river.upfallZ()));
    }
}
