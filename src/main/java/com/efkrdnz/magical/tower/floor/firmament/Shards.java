package com.efkrdnz.magical.tower.floor.firmament;

import com.efkrdnz.magical.tower.floor.Hash;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The shards: slabs of crust hundreds of blocks long, torn loose and standing at an angle, out
 * where breakage is near full. A ring of the greatest of them stands inside the Great Rift, rising
 * out of the sea along its walls. Each is an oriented box with torn edges, its long axis {@code a} leaning off the
 * vertical, cut through the column analytically.
 */
public final class Shards {
    public static final int SHARD_CELL = 360;
    private static final int RING = 12;
    private static final long SALT = 41;

    private final long seed;
    private final Noise noise;
    private final Tear tear;
    private final ConcurrentHashMap<Long, List<Shard>> cells = new ConcurrentHashMap<>();
    private final List<Shard> ring;

    public record Shard(int id, double cx, double cy, double cz, double ax, double ay, double az,
            double bx, double bz, double nx, double ny, double nz, double length, double width, double thickness) {
        /** How far the shard reaches from its centre, in x and z. */
        public double reach() {
            return length + width + thickness;
        }
    }

    public Shards(long seed, Noise noise, Tear tear) {
        this.seed = seed;
        this.noise = noise;
        this.tear = tear;
        this.ring = makeRing();
    }

    /** Every shard that may touch the 16 x 16 columns from (minX, minZ). */
    public List<Shard> near(int minX, int minZ) {
        List<Shard> found = new ArrayList<>();
        int i0 = Math.floorDiv(minX, SHARD_CELL);
        int j0 = Math.floorDiv(minZ, SHARD_CELL);
        for (int di = -2; di <= 2; di++) {
            for (int dj = -2; dj <= 2; dj++) {
                int i = i0 + di;
                int j = j0 + dj;
                for (Shard shard : cells.computeIfAbsent(Fragments.key(i, j), k -> makeCell(i, j))) {
                    if (touches(shard, minX, minZ)) {
                        found.add(shard);
                    }
                }
            }
        }
        for (Shard shard : ring) {
            if (touches(shard, minX, minZ)) {
                found.add(shard);
            }
        }
        return found;
    }

    public List<Shard> ring() {
        return ring;
    }

    private static boolean touches(Shard shard, int minX, int minZ) {
        double r = shard.reach();
        return shard.cx() + r >= minX && shard.cx() - r <= minX + 15 && shard.cz() + r >= minZ && shard.cz() - r <= minZ + 15;
    }

    private List<Shard> makeCell(int i, int j) {
        double x = (i + 0.2 + 0.6 * Hash.unit(seed, i, j, SALT)) * SHARD_CELL;
        double z = (j + 0.2 + 0.6 * Hash.unit(seed, i, j, SALT + 1)) * SHARD_CELL;
        if (tear.breakage(x, z) < 0.72 || Hash.unit(seed, i, j, SALT + 2) > 0.5) {
            return List.of();
        }
        int id = (int) Hash.of(seed, i, j, SALT + 3);
        double y = 200 + 450 * Hash.unit(seed, i, j, SALT + 4);
        double length = 170 + 250 * Hash.unit(seed, i, j, SALT + 5);
        double width = 30 + 50 * Hash.unit(seed, i, j, SALT + 6);
        double thickness = 5 + 8 * Hash.unit(seed, i, j, SALT + 7);
        double lean = Math.toRadians(18 + 47 * Hash.unit(seed, i, j, SALT + 8));
        double bearing = Hash.unit(seed, i, j, SALT + 9) * Math.PI * 2;
        return List.of(shard(id, x, y, z, lean, bearing, length, width, thickness));
    }

    private List<Shard> makeRing() {
        List<Shard> list = new ArrayList<>();
        for (int k = 0; k < RING; k++) {
            double angle = (k + 0.35 * Hash.unit(seed, k, 0, SALT + 10)) * Math.PI * 2 / RING;
            // They stand inside the chasm, rising out of the sea along its walls.
            double d = 0.72 + 0.22 * Hash.unit(seed, k, 0, SALT + 11);
            double u = Math.cos(angle) * Tear.RIFT_LONG * d;
            double v = Math.sin(angle) * Tear.RIFT_SHORT * d;
            double x = tear.riftX + u * tear.axisX() - v * tear.axisZ();
            double z = tear.riftZ + u * tear.axisZ() + v * tear.axisX();
            double outward = Math.atan2(z - tear.riftZ, x - tear.riftX);
            boolean inward = Hash.unit(seed, k, 0, SALT + 12) < 0.4;
            double bearing = inward ? outward + Math.PI : outward;
            double lean = Math.toRadians(12 + 23 * Hash.unit(seed, k, 0, SALT + 13));
            double length = 380 + 160 * Hash.unit(seed, k, 0, SALT + 14);
            double width = 60 + 50 * Hash.unit(seed, k, 0, SALT + 15);
            double thickness = 10 + 8 * Hash.unit(seed, k, 0, SALT + 16);
            double y = 300 + 200 * Hash.unit(seed, k, 0, SALT + 17);
            list.add(shard(-1 - k, x, y, z, lean, bearing, length, width, thickness));
        }
        return List.copyOf(list);
    }

    static Shard shard(int id, double x, double y, double z, double lean, double bearing,
            double length, double width, double thickness) {
        double ax = Math.sin(lean) * Math.cos(bearing);
        double ay = Math.cos(lean);
        double az = Math.sin(lean) * Math.sin(bearing);
        double bx = -Math.sin(bearing);
        double bz = Math.cos(bearing);
        // n = a x b, with b = (bx, 0, bz)
        double nx = ay * bz;
        double ny = az * bx - ax * bz;
        double nz = -ay * bx;
        return new Shard(id, x, y, z, ax, ay, az, bx, bz, nx, ny, nz, length, width, thickness);
    }

    /** Writes a shard into its column, over anything there. */
    public void column(Shard s, int x, int z, Column out) {
        double px = x + 0.5 - s.cx();
        double pz = z + 0.5 - s.cz();
        double[] span = span(s, px, pz, s.length(), s.width(), s.thickness());
        if (span == null) {
            return;
        }
        // Torn edges: the width frays along the shard's length, and its upper end is ragged.
        double mid = (span[0] + span[1]) * 0.5;
        double aMid = px * s.ax() + mid * s.ay() + pz * s.az();
        double bMid = px * s.bx() + pz * s.bz();
        double width = s.width() * (0.72 + 0.4 * noise.unit(aMid / 28.0, s.id() * 0.37, 2, SALT + 20));
        double length = s.length() - 45.0 * noise.unit(bMid / 15.0, s.id() * 0.53, 2, SALT + 21);
        span = span(s, px, pz, length, width, s.thickness());
        if (span == null) {
            return;
        }
        int lo = Math.max(Firmament.SEA_BOTTOM, (int) Math.ceil(span[0] + s.cy()));
        int hi = Math.min(Firmament.UPFALL_CEILING, (int) Math.floor(span[1] + s.cy()));
        double tip = length - 16.0 - 10.0 * noise.unit(bMid / 9.0, s.id() * 0.71, 1, SALT + 22);
        for (int y = lo; y <= hi; y++) {
            double py = y + 0.5 - s.cy();
            double a = px * s.ax() + py * s.ay() + pz * s.az();
            double n = px * s.nx() + py * s.ny() + pz * s.nz();
            boolean face = Math.abs(n) > s.thickness() - 1.3 || Math.abs(bMid) > width - 1.3;
            boolean band = Math.floorMod((int) Math.floor(a), 36) < 3;
            Mat mat;
            if (a > tip) {
                mat = Mat.RIFT_CRYSTAL;
            } else if (band) {
                mat = Mat.VEINED_STONE;
            } else {
                mat = face ? Mat.TORN_CRUST : Mat.SEAM_STONE;
            }
            out.set(y, mat);
        }
    }

    /** The y span, relative to the shard's centre, where the column at (px, pz) is inside the box. */
    static double[] span(Shard s, double px, double pz, double length, double width, double thickness) {
        double[] r = limit(px * s.ax() + pz * s.az(), s.ay(), length, -1e9, 1e9);
        if (r == null) {
            return null;
        }
        r = limit(px * s.bx() + pz * s.bz(), 0.0, width, r[0], r[1]);
        if (r == null) {
            return null;
        }
        return limit(px * s.nx() + pz * s.nz(), s.ny(), thickness, r[0], r[1]);
    }

    /** Narrows [lo, hi] to where |flat + ky * y| <= extent. */
    private static double[] limit(double flat, double ky, double extent, double lo, double hi) {
        if (Math.abs(ky) < 1e-6) {
            return Math.abs(flat) <= extent ? new double[] {lo, hi} : null;
        }
        double y1 = (-extent - flat) / ky;
        double y2 = (extent - flat) / ky;
        double a = Math.max(lo, Math.min(y1, y2));
        double b = Math.min(hi, Math.max(y1, y2));
        return a <= b ? new double[] {a, b} : null;
    }
}
