package com.efkrdnz.magical.tower.floor.firmament;

import static com.efkrdnz.magical.tower.floor.firmament.Noise.smooth;

import com.efkrdnz.magical.tower.floor.Hash;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The broken crust. The land is a Voronoi mosaic of {@value #CELL}-block cells, grouped into
 * plates of about {@value #PLATE} blocks. Each cell is a rigid {@link Body}: on the plateau every
 * body sits level and touching, so the land is whole but for a few cracks; with breakage the
 * plates drift apart, lift and tilt, and then the cells inside them do too, until the land is
 * islands hanging over the sea.
 */
public final class Fragments {
    public static final int CELL = 128;
    public static final int PLATE = 400;
    /** Gaps beyond this are ignored when looking for the nearest edge. */
    private static final double FAR = 90.0;

    private static final long SALT_CELL_X = 21;
    private static final long SALT_CELL_Z = 22;
    private static final long SALT_PLATE_X = 23;
    private static final long SALT_PLATE_Z = 24;
    private static final long SALT_LIFT = 25;
    private static final long SALT_TILT = 26;
    private static final long SALT_CRACK = 27;
    private static final long SALT_WARP = 28;
    private static final long SALT_FISSURE = 29;
    private static final long SALT_ABSENT = 30;
    private static final long SALT_GAP = 31;
    /** The rift's rim runs from its lip out to this rift distance: whole, level land, terraced down to the chasm. */
    public static final double RIM_OUTER = 1.9;

    private final long seed;
    private final Noise noise;
    private final Tear tear;
    private final ConcurrentHashMap<Long, Body> bodies = new ConcurrentHashMap<>();

    /**
     * One rigid piece of crust: its cell centre, its plate, and how far it has been lifted and
     * tilted. Its surface plane passes through {@link Firmament#BASE} plus the lift at its centre.
     */
    public record Body(int i, int j, double x, double z, long plate, double plateX, double plateZ,
            double lift, double plateTx, double plateTz, double cellTx, double cellTz, double breakage, double rim,
            boolean absent) {
        public long key() {
            return Fragments.key(i, j);
        }

        public double plane(double px, double pz) {
            return Firmament.BASE + lift + plateTx * (px - plateX) + plateTz * (pz - plateZ)
                    + cellTx * (px - x) + cellTz * (pz - z);
        }

        /** The steepest slope of the plane. */
        public double tilt() {
            return Math.hypot(plateTx + cellTx, plateTz + cellTz);
        }
    }

    /**
     * Where a column falls. {@code coast} is the distance to the nearest open gap (the island's
     * shore), {@code edge} the distance to the nearest void of any kind, a crack or fissure as well.
     * Both are negative in the void.
     */
    public record Ground(Body body, double breakage, double rift, double rim, double coast, double edge) {
        public boolean land() {
            return edge > 0.0;
        }
    }

    public Fragments(long seed, Noise noise, Tear tear) {
        this.seed = seed;
        this.noise = noise;
        this.tear = tear;
    }

    public static long key(int i, int j) {
        return ((long) i << 32) ^ (j & 0xFFFFFFFFL);
    }

    public double cellX(int i, int j) {
        return (i + 0.12 + 0.76 * Hash.unit(seed, i, j, SALT_CELL_X)) * CELL;
    }

    public double cellZ(int i, int j) {
        return (j + 0.12 + 0.76 * Hash.unit(seed, i, j, SALT_CELL_Z)) * CELL;
    }

    public Body body(int i, int j) {
        return bodies.computeIfAbsent(key(i, j), k -> makeBody(i, j));
    }

    private Body makeBody(int i, int j) {
        double x = cellX(i, j);
        double z = cellZ(i, j);
        int pi0 = Math.floorDiv((int) Math.floor(x), PLATE);
        int pj0 = Math.floorDiv((int) Math.floor(z), PLATE);
        double best = Double.MAX_VALUE;
        int bi = pi0;
        int bj = pj0;
        double px = 0;
        double pz = 0;
        for (int di = -1; di <= 1; di++) {
            for (int dj = -1; dj <= 1; dj++) {
                int a = pi0 + di;
                int b = pj0 + dj;
                double cx = (a + 0.15 + 0.7 * Hash.unit(seed, a, b, SALT_PLATE_X)) * PLATE;
                double cz = (b + 0.15 + 0.7 * Hash.unit(seed, a, b, SALT_PLATE_Z)) * PLATE;
                double d = (cx - x) * (cx - x) + (cz - z) * (cz - z);
                if (d < best) {
                    best = d;
                    bi = a;
                    bj = b;
                    px = cx;
                    pz = cz;
                }
            }
        }
        long plate = key(bi, bj);
        double plateBreak = tear.breakage(px, pz);
        double cellBreak = tear.breakage(x, z);
        double rim = rim(tear.riftDistance(x, z));
        double calm = 1.0 - smooth(0.0, 0.5, rim);
        // Out in the torn lands whole pieces are gone, in clusters, leaving open lagoons of sky.
        double cluster = smooth(-0.3, 0.5, noise.fbm(x / 1400.0, z / 1400.0, 2, SALT_ABSENT));
        boolean absent = rim < 0.05 && Hash.unit(seed, i, j, SALT_ABSENT) < 0.45 * smooth(0.35, 0.95, cellBreak) * cluster;
        double plateLift = (Hash.unit(seed, bi, bj, SALT_LIFT) * 2 - 1) * 250.0 * smooth(0.15, 0.6, plateBreak);
        double cellLift = (Hash.unit(seed, i, j, SALT_LIFT) * 2 - 1) * 110.0 * smooth(0.6, 0.95, cellBreak);
        double plateAngle = Hash.unit(seed, bi, bj, SALT_TILT) * Math.PI * 2;
        double plateSlope = 0.2 * Hash.unit(seed, bi, bj, SALT_TILT + 1) * smooth(0.2, 0.7, plateBreak);
        double cellAngle = Hash.unit(seed, i, j, SALT_TILT) * Math.PI * 2;
        double cellSlope = 0.42 * Hash.unit(seed, i, j, SALT_TILT + 1) * smooth(0.65, 1.0, cellBreak);
        return new Body(i, j, x, z, plate, px, pz, (plateLift + cellLift) * calm,
                Math.cos(plateAngle) * plateSlope * calm, Math.sin(plateAngle) * plateSlope * calm,
                Math.cos(cellAngle) * cellSlope * calm, Math.sin(cellAngle) * cellSlope * calm, cellBreak, rim, absent);
    }

    public static double rim(double rift) {
        return 1.0 - smooth(1.0, RIM_OUTER, rift);
    }

    /** The open gap between two plates, by breakage. */
    public static double plateGap(double breakage) {
        return 72.0 * smooth(0.12, 0.55, breakage);
    }

    /** The open gap between two cells of one plate, by breakage. */
    public static double cellGap(double breakage) {
        return 46.0 * smooth(0.45, 0.9, breakage);
    }

    public Ground at(double x, double z) {
        double breakage = tear.breakage(x, z);
        double rift = tear.riftDistance(x, z);
        double rim = rim(rift);
        double wx = x + 28.0 * noise.fbm(x / 110.0, z / 110.0, 2, SALT_WARP) + 6.0 * noise.grad(x / 21.0, z / 21.0, SALT_WARP + 2);
        double wz = z + 28.0 * noise.fbm(x / 110.0, z / 110.0, 2, SALT_WARP + 1) + 6.0 * noise.grad(x / 21.0, z / 21.0, SALT_WARP + 3);
        int i0 = Math.floorDiv((int) Math.floor(wx), CELL);
        int j0 = Math.floorDiv((int) Math.floor(wz), CELL);
        double[] cx = new double[9];
        double[] cz = new double[9];
        int nearest = 0;
        double best = Double.MAX_VALUE;
        for (int n = 0; n < 9; n++) {
            int i = i0 + n / 3 - 1;
            int j = j0 + n % 3 - 1;
            cx[n] = cellX(i, j);
            cz[n] = cellZ(i, j);
            double d = (cx[n] - wx) * (cx[n] - wx) + (cz[n] - wz) * (cz[n] - wz);
            if (d < best) {
                best = d;
                nearest = n;
            }
        }
        Body home = body(i0 + nearest / 3 - 1, j0 + nearest % 3 - 1);
        if (home.absent()) {
            return new Ground(home, breakage, rift, rim, -1.0, -1.0);
        }
        double radius = Math.sqrt(x * x + z * z);
        // Near the rift the rim holds together: no gaps, cracks or fissures.
        double hold = 1.0 - smooth(0.0, 0.5, rim);
        double coast = Double.MAX_VALUE;
        double edge = Double.MAX_VALUE;
        for (int n = 0; n < 9; n++) {
            if (n == nearest) {
                continue;
            }
            double dx = cx[n] - cx[nearest];
            double dz = cz[n] - cz[nearest];
            double len = Math.sqrt(dx * dx + dz * dz);
            double e = ((cx[nearest] + cx[n]) * 0.5 - wx) * dx / len + ((cz[nearest] + cz[n]) * 0.5 - wz) * dz / len;
            if (e > FAR) {
                continue;
            }
            Body other = body(i0 + n / 3 - 1, j0 + n % 3 - 1);
            boolean samePlate = other.plate() == home.plate();
            double gap = (samePlate ? cellGap(breakage) : plateGap(breakage)) * hold * spread(home.key(), other.key());
            if (other.absent()) {
                gap = Math.max(gap, 24.0);
            }
            double crack = samePlate && rim < 0.3 ? crack(home.key(), other.key(), breakage, radius) : 0.0;
            if (gap > 0.5) {
                coast = Math.min(coast, e - gap * 0.5);
            }
            edge = Math.min(edge, e - Math.max(gap, crack) * 0.5);
        }
        double lip = (rift - 1.0) * Tear.RIFT_SHORT;
        coast = Math.min(coast, lip);
        edge = Math.min(edge, Math.min(lip, rim < 0.2 ? fissure(x, z, radius) : Double.MAX_VALUE));
        return new Ground(home, breakage, rift, rim, coast, edge);
    }

    /** How much wider or narrower than usual the gap between two cells is: some pairs barely part. */
    private double spread(long a, long b) {
        return 0.55 + 0.9 * Hash.unit(seed, Math.min(a, b), Math.max(a, b), SALT_GAP);
    }

    /** The width of the crack between two cells of one plate, or 0 if their seam holds. */
    private double crack(long a, long b, double breakage, double radius) {
        if (radius < Tear.CALM_RADIUS) {
            return 0.0;
        }
        long lo = Math.min(a, b);
        long hi = Math.max(a, b);
        double chance = 0.10 + 0.55 * smooth(0.0, 0.4, breakage);
        if (Hash.unit(seed, lo, hi, SALT_CRACK) >= chance) {
            return 0.0;
        }
        return 1.5 + 3.5 * Hash.unit(seed, lo, hi, SALT_CRACK + 1);
    }

    /**
     * The distance to the nearest fissure: long ridged cracks 1 to 4 blocks wide that cut clean
     * through the land, the only caves the Firmament has. Looking down one shows the light below.
     */
    private double fissure(double x, double z, double radius) {
        if (radius < Tear.CALM_RADIUS + 40.0) {
            return Double.MAX_VALUE;
        }
        double mask = noise.grad(x / 620.0, z / 620.0, SALT_FISSURE);
        if (mask < 0.1) {
            return Double.MAX_VALUE;
        }
        // Turned off the noise's lattice and summed over two octaves, so no fissure runs along a grid line.
        double u = (x * 0.866 - z * 0.5) / 240.0;
        double v = (x * 0.5 + z * 0.866) / 240.0;
        double line = Math.abs(noise.fbm(u + 0.37, v + 0.61, 2, SALT_FISSURE + 1)) / 0.0048;
        double half = (0.7 + 1.5 * noise.unit(x / 80.0, z / 80.0, 1, SALT_FISSURE + 2)) * smooth(0.1, 0.35, mask);
        return line - half;
    }
}
