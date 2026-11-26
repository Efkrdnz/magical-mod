package com.efkrdnz.magical.tower.floor.firmament;

import static com.efkrdnz.magical.tower.floor.firmament.Noise.smooth;

import com.efkrdnz.magical.tower.floor.Hash;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The torn tethers: spans of crust still strung between islands that drifted apart. Each is a
 * quadratic curve from a cliff of one island to a cliff of its neighbour, arching up or sagging
 * down. A third have snapped and hang from one side with a crystal at the break, and some are flat
 * strata ribbons that twist as they cross.
 *
 * <p>The curve's control point stands straight above the middle of its ends, so seen from above
 * every tether is a straight line and a column finds its place on it exactly.
 */
public final class Tethers {
    private static final long SALT = 51;
    /** Neighbouring cells, each pair once: the first four are next door, the rest a cell beyond. */
    private static final int[][] NEIGHBOURS = {{1, 0}, {0, 1}, {1, 1}, {1, -1}, {2, 0}, {0, 2}, {2, 1}, {1, 2}, {2, -1}, {1, -2}};
    private static final int NEXT_DOOR = 4;
    /** A tether sinks this far into the land at either end. */
    private static final double ANCHOR = 10.0;

    private final long seed;
    private final Noise noise;
    private final Tear tear;
    private final Fragments fragments;
    private final FirmamentTerrain terrain;
    private final ConcurrentHashMap<Long, List<Tether>> cells = new ConcurrentHashMap<>();

    /**
     * A tether from A to B with control height {@code cy}, kept over t in [t0, t1]. {@code free} is
     * -1 when it broke at t0, 1 when it broke at t1, else 0.
     */
    public record Tether(int id, double ax, double ay, double az, double bx, double by, double bz, double cy,
            double t0, double t1, int free, boolean ribbon, double radius, double thickness, double twist, double phase) {
        public double length() {
            return Math.hypot(bx - ax, bz - az);
        }

        public double y(double t) {
            double s = 1 - t;
            return s * s * ay + 2 * t * s * cy + t * t * by;
        }
    }

    public Tethers(long seed, Noise noise, Tear tear, Fragments fragments, FirmamentTerrain terrain) {
        this.seed = seed;
        this.noise = noise;
        this.tear = tear;
        this.fragments = fragments;
        this.terrain = terrain;
    }

    public List<Tether> near(int minX, int minZ) {
        List<Tether> found = new ArrayList<>();
        int i0 = Math.floorDiv(minX, Fragments.CELL);
        int j0 = Math.floorDiv(minZ, Fragments.CELL);
        for (int di = -3; di <= 3; di++) {
            for (int dj = -3; dj <= 3; dj++) {
                int i = i0 + di;
                int j = j0 + dj;
                for (Tether t : cells.computeIfAbsent(Fragments.key(i, j), k -> makeCell(i, j))) {
                    double pad = t.radius() + 2;
                    if (Math.max(t.ax(), t.bx()) + pad >= minX && Math.min(t.ax(), t.bx()) - pad <= minX + 15
                            && Math.max(t.az(), t.bz()) + pad >= minZ && Math.min(t.az(), t.bz()) - pad <= minZ + 15) {
                        found.add(t);
                    }
                }
            }
        }
        return found;
    }

    private List<Tether> makeCell(int i, int j) {
        List<Tether> list = new ArrayList<>();
        for (int n = 0; n < NEIGHBOURS.length; n++) {
            int ni = i + NEIGHBOURS[n][0];
            int nj = j + NEIGHBOURS[n][1];
            long a = Fragments.key(i, j);
            long b = Fragments.key(ni, nj);
            boolean great = n >= NEXT_DOOR;
            if (Hash.unit(seed, a, b, SALT) > (great ? 0.035 : 0.16)) {
                continue;
            }
            Tether t = make(fragments.body(i, j), fragments.body(ni, nj), (int) Hash.of(seed, a, b, SALT + 1), a, b, great);
            if (t != null) {
                list.add(t);
            }
        }
        return List.copyOf(list);
    }

    private Tether make(Fragments.Body from, Fragments.Body to, int id, long a, long b, boolean great) {
        double mx = (from.x() + to.x()) * 0.5;
        double mz = (from.z() + to.z()) * 0.5;
        double breakage = tear.breakage(mx, mz);
        if (breakage < 0.25 || breakage > 0.95 || tear.riftDistance(mx, mz) < 1.3) {
            return null;
        }
        if (from.absent() || to.absent() || (!great && from.plate() == to.plate() && Fragments.cellGap(breakage) < 10)) {
            return null;
        }
        double[] shoreA = shore(from, to);
        double[] shoreB = shore(to, from);
        if (shoreA == null || shoreB == null) {
            return null;
        }
        double ax = shoreA[0];
        double az = shoreA[1];
        double bx = shoreB[0];
        double bz = shoreB[1];
        if (Math.hypot(bx - ax, bz - az) < 2 * ANCHOR + 12) {
            return null;
        }
        FirmamentTerrain.Land landA = terrain.land((int) Math.floor(ax), (int) Math.floor(az));
        FirmamentTerrain.Land landB = terrain.land((int) Math.floor(bx), (int) Math.floor(bz));
        if (landA == null || landB == null) {
            return null;
        }
        double ay = landA.top() - 8 - 30 * Hash.unit(seed, a, b, SALT + 2);
        double by = landB.top() - 8 - 30 * Hash.unit(seed, a, b, SALT + 3);
        // A great tether always arches, high over whatever lies between.
        double sag = great ? 60 + 110 * Hash.unit(seed, a, b, SALT + 4) : -35 + 105 * Hash.unit(seed, a, b, SALT + 4);
        double cy = (ay + by) * 0.5 + 2 * sag;
        boolean ribbon = Hash.unit(seed, a, b, SALT + 5) < 0.22;
        double radius = (ribbon ? 6 + 4 * Hash.unit(seed, a, b, SALT + 6) : 3 + 4 * Hash.unit(seed, a, b, SALT + 6)) * (great ? 1.5 : 1.0);
        double t0 = 0;
        double t1 = 1;
        int free = 0;
        double snap = Hash.unit(seed, a, b, SALT + 7);
        if (snap < 0.3) {
            double at = 0.3 + 0.4 * Hash.unit(seed, a, b, SALT + 8);
            if (snap < 0.15) {
                t1 = at;
                free = 1;
            } else {
                t0 = at;
                free = -1;
            }
        }
        double twist = 0.5 + 1.1 * Hash.unit(seed, a, b, SALT + 9);
        double phase = Hash.unit(seed, a, b, SALT + 10) * Math.PI;
        return new Tether(id, ax, ay, az, bx, by, bz, cy, t0, t1, free, ribbon, radius, 1.6, twist, phase);
    }

    /**
     * Where a tether from one body toward another is anchored: walking from the body's centre toward
     * the other's, the last point still on it, then {@link #ANCHOR} back into the land.
     */
    private double[] shore(Fragments.Body from, Fragments.Body to) {
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        double len = Math.hypot(dx, dz);
        dx /= len;
        dz /= len;
        double last = -1;
        for (double t = 0; t < len; t += 2) {
            Fragments.Ground ground = fragments.at(from.x() + dx * t, from.z() + dz * t);
            if (!ground.land() || ground.body() != from) {
                break;
            }
            last = t;
        }
        if (last < ANCHOR) {
            return null;
        }
        double t = last - ANCHOR;
        return new double[] {from.x() + dx * t, from.z() + dz * t};
    }

    /** Writes a tether into its column, filling only air. */
    public void column(Tether tether, int x, int z, Column out) {
        double dx = tether.bx() - tether.ax();
        double dz = tether.bz() - tether.az();
        double len = Math.hypot(dx, dz);
        double px = x + 0.5 - tether.ax();
        double pz = z + 0.5 - tether.az();
        double t = (px * dx + pz * dz) / (len * len);
        if (t < tether.t0() || t > tether.t1()) {
            return;
        }
        double across = (px * dz - pz * dx) / len;
        double toFree = tether.free() == 1 ? (tether.t1() - t) * len : tether.free() == -1 ? (t - tether.t0()) * len : 1e9;
        double fray = 0.8 + 0.4 * noise.unit(t * len / 6.0, tether.id() * 0.31, 1, SALT + 20);
        double scale = (0.85 + 0.15 * Math.abs(2 * t - 1)) * (toFree < 14 ? 0.35 + 0.65 * smooth(0, 14, toFree) * fray : 1.0);
        double width = tether.radius() * scale;
        double slope = (2 * (1 - t) * (tether.cy() - tether.ay()) + 2 * t * (tether.by() - tether.cy())) / len;
        double stretch = Math.sqrt(1 + slope * slope);
        double centre = tether.y(t);
        double lo;
        double hi;
        if (!tether.ribbon()) {
            if (Math.abs(across) >= width) {
                return;
            }
            double h = Math.sqrt(width * width - across * across) * stretch;
            lo = centre - h;
            hi = centre + h;
        } else {
            double phi = tether.phase() + tether.twist() * Math.PI * 2 * t;
            double c = Math.cos(phi);
            double s = Math.sin(phi);
            double w2 = width * width;
            double t2 = tether.thickness() * tether.thickness();
            double qa = s * s / w2 + c * c / t2;
            double qb = 2 * across * c * s * (1 / w2 - 1 / t2);
            double qc = across * across * (c * c / w2 + s * s / t2) - 1;
            double disc = qb * qb - 4 * qa * qc;
            if (disc < 0) {
                return;
            }
            double root = Math.sqrt(disc);
            lo = centre + (-qb - root) / (2 * qa) * stretch;
            hi = centre + (-qb + root) / (2 * qa) * stretch;
        }
        int bottom = (int) Math.round(lo);
        int top = (int) Math.round(hi);
        if (top < bottom) {
            return;
        }
        boolean band = Math.floorMod((int) Math.floor(t * len), 20) < 2;
        for (int y = bottom; y <= top; y++) {
            Mat mat;
            if (toFree < 4) {
                mat = Mat.RIFT_CRYSTAL;
            } else if (y == top && !tether.ribbon() && Math.abs(slope) < 0.7) {
                mat = Mat.STARMOSS;
            } else if (y == bottom) {
                mat = Mat.TORN_CRUST;
            } else if (band) {
                mat = Mat.VEINED_STONE;
            } else {
                mat = tether.ribbon() ? Mat.CALCITE : Mat.TUFF;
            }
            out.fillAir(y, mat);
        }
        if (!tether.ribbon() && Hash.unit(seed, x, z, SALT + 21) < 0.08) {
            int vine = 2 + (int) (8 * Hash.unit(seed, x, z, SALT + 22));
            for (int y = bottom - 1; y >= bottom - vine && y > Firmament.LOWEST_LAND; y--) {
                out.fillAir(y, Mat.VEIL_VINE);
            }
        }
    }
}
