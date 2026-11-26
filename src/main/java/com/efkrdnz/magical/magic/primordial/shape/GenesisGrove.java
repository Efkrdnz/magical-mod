package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.apex.ApexNoise;
import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import java.util.Arrays;
import net.minecraft.core.BlockPos;

/**
 * Genesis's Wildwood: trunks rise instead of stone. A forest of giant trees grows all at once over the
 * reach - three-wide trunks with buttress roots, branches thrown out as the trunk passes them, crowns
 * that open from their middles - round one <b>world tree</b> at the aim: a fluted trunk flared into
 * buttresses at its foot, climbing eighty blocks to a crown forty wide, its great limbs ending in crowns
 * of their own. Root lines run out over the ground from every foot, rooting whatever stands on them.
 * Pure: the law, the renderer and the screen read the same trees.
 */
public final class GenesisGrove {
    /** What a planned cell lays; the law turns each into a block. */
    public static final int TRUNK = 0;
    public static final int BRANCH = 1;
    public static final int LEAVES = 2;
    public static final int BLOSSOM = 3;
    public static final int ROOT = 4;
    public static final int ROOT_GROUND = 5;
    /** The world tree's own wood, redder than the forest round it, so it never reads as a black pillar. */
    public static final int GIANT_WOOD = 6;

    /** Share of the law the trunks take to reach their height. */
    public static final double TRUNK_SHARE = 0.55D;
    /** Share of the law at which the crowns start to open, and how long they take. */
    public static final double CROWN_FROM = 0.4D;
    public static final double CROWN_SHARE = 0.35D;
    /** Share of the law the root lines take to run out. */
    public static final double ROOT_SHARE = 0.4D;
    /** No ordinary tree stands nearer the world tree than this. */
    public static final double CLEARING = 28.0D;
    private static final int TRIES = 2500;
    private static final double SPACING = 12.0D;
    private static final int BRANCHES = 4;
    private static final int ROOT_LINES = 5;
    private static final int GIANT_LIMBS = 7;
    private static final int GIANT_RIDGES = 8;
    private static final int GIANT_ROOT_LINES = 12;
    private static final int GIANT_LOBES = 6;
    private static final double EASE = 2.0D;

    private final int duration;
    private final long seed;
    private final int count;
    private final double[] tx;
    private final double[] tz;
    private final int[] height;
    private final double[] crown;
    private final int giantHeight;
    private final double giantCrown;
    private final double reach;

    private GenesisGrove(double radius, int duration, long seed) {
        double disc = Math.max(40.0D, radius);
        this.duration = Math.max(100, duration);
        this.seed = seed;
        int wanted = (int) Math.max(10, Math.min(90, Math.round(60.0D * (disc / 110.0D) * (disc / 110.0D))));
        double[] x = new double[wanted];
        double[] z = new double[wanted];
        int placed = 0;
        double far = disc * 0.9D;
        for (int i = 0; i < TRIES && placed < wanted; i++) {
            double angle = ApexNoise.roll(i, 0, 21, seed) * Math.PI * 2.0D;
            double out = CLEARING + Math.sqrt(ApexNoise.roll(i, 1, 21, seed)) * Math.max(4.0D, far - CLEARING);
            double px = Math.round(Math.cos(angle) * out);
            double pz = Math.round(Math.sin(angle) * out);
            boolean clear = true;
            for (int j = 0; j < placed && clear; j++) {
                clear = Math.hypot(px - x[j], pz - z[j]) >= SPACING;
            }
            if (clear) {
                x[placed] = px;
                z[placed] = pz;
                placed++;
            }
        }
        this.count = placed;
        this.tx = Arrays.copyOf(x, placed);
        this.tz = Arrays.copyOf(z, placed);
        this.height = new int[placed];
        this.crown = new double[placed];
        double edge = 60.0D;
        for (int i = 0; i < placed; i++) {
            height[i] = 20 + (int) Math.round(14.0D * ApexNoise.roll(i, 2, 21, seed));
            crown[i] = 6.5D + 3.0D * ApexNoise.roll(i, 3, 21, seed);
            edge = Math.max(edge, Math.hypot(tx[i], tz[i]) + 20.0D);
        }
        this.giantHeight = 72 + (int) Math.round(16.0D * ApexNoise.roll(0, 9, 23, seed));
        this.giantCrown = 20.0D;
        this.reach = edge;
    }

    public static GenesisGrove of(double radius, int duration, double angle) {
        return new GenesisGrove(radius, duration, Double.doubleToLongBits(angle) * 0x9E3779B97F4A7C15L ^ 0x7EE5L);
    }

    public int trees() { return count; }
    public double treeX(int i) { return tx[i]; }
    public double treeZ(int i) { return tz[i]; }
    public int treeHeight(int i) { return height[i]; }
    public double crownRadius(int i) { return crown[i]; }
    /** The world tree stands at the aim. */
    public int giantHeight() { return giantHeight; }
    public double giantCrown() { return giantCrown; }
    public double extent() { return reach; }

    public int length() {
        return duration;
    }

    /** How far up its trunk a tree has grown at {@code t}, as a share: eased, all trees together. */
    public double grown(double t) {
        double u = t <= 0.0D ? 0.0D : Math.min(1.0D, t / (duration * TRUNK_SHARE));
        return 1.0D - Math.pow(1.0D - u, EASE);
    }

    /** How far the crowns have opened at {@code t}, 0..1. */
    public double opened(double t) {
        double u = (t - duration * CROWN_FROM) / (duration * CROWN_SHARE);
        return u <= 0.0D ? 0.0D : Math.min(1.0D, u);
    }

    private int trunkDue(int k, int n) {
        double v = Math.min(1.0D, (k + 1.0D) / n);
        return (int) Math.ceil(duration * TRUNK_SHARE * (1.0D - Math.pow(1.0D - v, 1.0D / EASE)));
    }

    private static long cell(int x, int y, int z) {
        return BlockPos.asLong(x, y, z);
    }

    /** Every trunk, branch, crown and root line, in the order it grows. {@code ground} is each column's first free block. */
    public PrimordialEdits plan(MovingGround.Heights ground, int ox, int oz, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        giant(edits, ground, ox, oz);
        for (int i = 0; i < count; i++) {
            int x = ox + (int) tx[i];
            int z = oz + (int) tz[i];
            int base = ground.top(x, z);
            trunk(edits, i, x, base, z);
            branches(edits, i, x, base, z);
            roots(edits, ground, i, x, z);
        }
        return edits.build();
    }

    /** A three-wide trunk with buttresses flared out at its foot. */
    private void trunk(PrimordialEdits.Builder edits, int i, int x, int base, int z) {
        int n = height[i];
        int payload = PrimordialCell.of(PrimordialCell.CUSTOM, TRUNK);
        for (int k = 0; k < n; k++) {
            int due = trunkDue(k, n);
            for (int ax = -1; ax <= 1; ax++) {
                for (int az = -1; az <= 1; az++) {
                    edits.add(cell(x + ax, base + k, z + az), due, payload);
                }
            }
        }
        for (int side = 0; side < 4; side++) {
            int sx = side == 0 ? 2 : side == 1 ? -2 : 0;
            int sz = side == 2 ? 2 : side == 3 ? -2 : 0;
            int tall = 2 + (int) (ApexNoise.roll(i, side, 31, seed) * 3.0D);
            for (int k = 0; k < tall; k++) {
                edits.add(cell(x + sx, base + k, z + sz), trunkDue(k, n), payload);
            }
        }
    }

    /** Branches thrown out as the trunk passes them, each ending in a blob of leaves; the crown over the top. */
    private void branches(PrimordialEdits.Builder edits, int i, int x, int base, int z) {
        int n = height[i];
        int wood = PrimordialCell.of(PrimordialCell.CUSTOM, BRANCH);
        double turn = ApexNoise.roll(i, 5, 21, seed) * Math.PI * 2.0D;
        for (int b = 0; b < BRANCHES; b++) {
            double bearing = turn + b * Math.PI * 2.0D / BRANCHES + 0.4D * (ApexNoise.roll(i, b, 41, seed) - 0.5D);
            int from = (int) Math.round(n * (0.55D + 0.25D * ApexNoise.roll(i, b, 42, seed)));
            int length = 5 + (int) (ApexNoise.roll(i, b, 43, seed) * 4.0D);
            int start = trunkDue(Math.min(from, n - 1), n);
            double ux = Math.cos(bearing);
            double uz = Math.sin(bearing);
            int ex = x;
            int ey = base + from;
            int ez = z;
            for (int j = 1; j <= length; j++) {
                ex = x + (int) Math.round(ux * (j + 1.0D));
                ez = z + (int) Math.round(uz * (j + 1.0D));
                ey = base + from + j / 2;
                edits.add(cell(ex, ey, ez), start + j * 3, wood);
            }
            leafBlob(edits, ex, ey + 1, ez, 3.2D, 2, i * 16 + b, start + length * 3);
        }
        leafBlob(edits, x, base + n - 1, z, crown[i], 2, i * 16 + 15, (int) (duration * CROWN_FROM));
    }

    /**
     * The world tree: a fluted trunk tapering from six blocks to three, flared into buttresses at the
     * foot; seven great limbs climbing out of it, each ending in a crown of its own; one vast crown over
     * the top; root ridges arching out over the ground and long root lines past them.
     */
    private void giant(PrimordialEdits.Builder edits, MovingGround.Heights ground, int ox, int oz) {
        int base = ground.top(ox, oz);
        int n = giantHeight;
        int wood = PrimordialCell.of(PrimordialCell.CUSTOM, GIANT_WOOD);
        for (int k = 0; k < n; k++) {
            double r = 7.5D - 3.5D * k / n;
            if (k < 14) {
                double flare = 1.0D - k / 14.0D;
                r += 5.0D * flare * flare;
            }
            int due = trunkDue(k, n);
            int ri = (int) Math.ceil(r + 1.0D);
            for (int ax = -ri; ax <= ri; ax++) {
                for (int az = -ri; az <= ri; az++) {
                    // Fluted, never a cylinder: the bark folds in and out round the trunk.
                    double flute = 0.55D * Math.sin(Math.atan2(az, ax) * 9.0D + k * 0.06D) + 0.35D * (ApexNoise.roll(ax, k, az, seed ^ 0x61L) - 0.5D);
                    if (Math.hypot(ax, az) <= r + flute) {
                        edits.add(cell(ox + ax, base + k, oz + az), due, wood);
                    }
                }
            }
        }
        double turn = ApexNoise.roll(0, 10, 23, seed) * Math.PI * 2.0D;
        for (int b = 0; b < GIANT_LIMBS; b++) {
            double bearing = turn + b * Math.PI * 2.0D / GIANT_LIMBS + 0.35D * (ApexNoise.roll(b, 11, 23, seed) - 0.5D);
            int from = (int) Math.round(n * (0.45D + 0.4D * ApexNoise.roll(b, 12, 23, seed)));
            int length = 16 + (int) (ApexNoise.roll(b, 13, 23, seed) * 10.0D);
            double climb = 0.45D + 0.2D * ApexNoise.roll(b, 14, 23, seed);
            limb(edits, ox, base + from, oz, bearing, length, climb, 3.0D - 1.2D * from / n, trunkDue(Math.min(from, n - 1), n), b);
        }
        int crownFrom = Math.max((int) (duration * CROWN_FROM), trunkDue((int) (n * 0.9D), n));
        leafBlob(edits, ox, base + n - 2, oz, giantCrown * 0.8D, (int) Math.round(giantCrown * 0.3D), 0x7E7, crownFrom);
        // Lobes round the crown at different heights, so it billows rather than sitting on the trunk like a cap.
        for (int lobe = 0; lobe < GIANT_LOBES; lobe++) {
            double bearing = turn + (lobe + 0.3D * ApexNoise.roll(lobe, 18, 23, seed)) * Math.PI * 2.0D / GIANT_LOBES;
            double out = giantCrown * (0.5D + 0.2D * ApexNoise.roll(lobe, 19, 23, seed));
            int lift = (int) Math.round(-8.0D + 10.0D * ApexNoise.roll(lobe, 20, 23, seed));
            double r = giantCrown * (0.42D + 0.12D * ApexNoise.roll(lobe, 21, 23, seed));
            leafBlob(edits, ox + (int) Math.round(Math.cos(bearing) * out), base + n - 2 + lift, oz + (int) Math.round(Math.sin(bearing) * out),
                    r, 3, 0x7F0 + lobe, crownFrom + lobe * 6);
        }
        for (int ridge = 0; ridge < GIANT_RIDGES; ridge++) {
            double bearing = turn + (ridge + 0.5D) * Math.PI * 2.0D / GIANT_RIDGES;
            ridge(edits, ground, ox, oz, bearing, 14 + (int) (ApexNoise.roll(ridge, 15, 23, seed) * 10.0D));
        }
        double rootTurn = ApexNoise.roll(0, 16, 23, seed) * Math.PI * 2.0D;
        int run = (int) (duration * ROOT_SHARE);
        for (int line = 0; line < GIANT_ROOT_LINES; line++) {
            double bearing = rootTurn + line * Math.PI * 2.0D / GIANT_ROOT_LINES;
            int length = 30 + (int) (ApexNoise.roll(line, 17, 23, seed) * 16.0D);
            rootLine(edits, ground, ox, oz, bearing, 11, length, run, line * 37 + 900);
        }
    }

    /** A great limb: a thick beam leaving the trunk steeply and levelling out, thinning, crowned at its end. */
    private void limb(PrimordialEdits.Builder edits, int x, int y, int z, double bearing, int length, double climb, double thick, int start, int salt) {
        int wood = PrimordialCell.of(PrimordialCell.CUSTOM, GIANT_WOOD);
        double ux = Math.cos(bearing);
        double uz = Math.sin(bearing);
        int px = x;
        int py = y;
        int pz = z;
        for (int j = 0; j <= length; j++) {
            double s = (double) j / length;
            px = (int) Math.floor(x + 0.5D + ux * (j + 3.0D));
            pz = (int) Math.floor(z + 0.5D + uz * (j + 3.0D));
            py = y + (int) Math.round(climb * j * (1.3D - 0.6D * s));
            double r = Math.max(0.8D, thick * (1.0D - 0.6D * s));
            int ri = (int) Math.ceil(r);
            int due = start + j * 2;
            for (int ax = -ri; ax <= ri; ax++) {
                for (int ay = -ri; ay <= ri; ay++) {
                    for (int az = -ri; az <= ri; az++) {
                        if (ax * ax + ay * ay + az * az <= r * r + 0.3D) {
                            edits.add(cell(px + ax, py + ay, pz + az), due, wood);
                        }
                    }
                }
            }
            if (j == length / 2) {
                leafBlob(edits, px, py + 2, pz, 4.2D, 2, salt * 16 + 300, due + 20);
            }
        }
        leafBlob(edits, px, py + 1, pz, 6.5D, 3, salt * 16 + 301, start + length * 2);
    }

    /** A root ridge: a wall of wood from the trunk's flank out over the ground, tallest at the trunk. */
    private void ridge(PrimordialEdits.Builder edits, MovingGround.Heights ground, int ox, int oz, double bearing, int length) {
        int wood = PrimordialCell.of(PrimordialCell.CUSTOM, GIANT_WOOD);
        double ux = Math.cos(bearing);
        double uz = Math.sin(bearing);
        int sx = (int) Math.round(-uz);
        int sz = (int) Math.round(ux);
        for (int j = 0; j <= length; j++) {
            double s = (double) j / length;
            int x = ox + (int) Math.round(ux * (8.0D + j));
            int z = oz + (int) Math.round(uz * (8.0D + j));
            int floor = ground.top(x, z);
            int tall = (int) Math.round(6.0D * (1.0D - s) * (1.0D - s));
            int due = (int) Math.round(duration * 0.15D * s);
            for (int k = -1; k <= tall; k++) {
                edits.add(cell(x, floor + k, z), due, wood);
            }
            if (j < length * 0.6D) {
                int beside = ground.top(x + sx, z + sz);
                for (int k = -1; k < tall; k++) {
                    edits.add(cell(x + sx, beside + k, z + sz), due, wood);
                }
            }
        }
    }

    /** A flattened ball of leaves opening from its middle outward, reaching {@code below} layers under its centre. */
    private void leafBlob(PrimordialEdits.Builder edits, int cx, int cy, int cz, double r, int below, int salt, int from) {
        int ri = (int) Math.ceil(r);
        int open = (int) (duration * CROWN_SHARE);
        for (int ax = -ri; ax <= ri; ax++) {
            for (int ay = -below; ay <= (int) Math.ceil(r * 0.6D); ay++) {
                for (int az = -ri; az <= ri; az++) {
                    double d = Math.sqrt(ax * ax + az * az + (ay * 1.6D) * (ay * 1.6D)) / r;
                    double rag = 0.85D + 0.3D * ApexNoise.roll(cx + ax, cy + ay, cz + az, seed ^ salt);
                    if (d > rag) {
                        continue;
                    }
                    int kind = ApexNoise.roll(cx + ax, cy + ay, cz + az, seed ^ 0xB10L) < 0.18D ? BLOSSOM : LEAVES;
                    int due = from + (int) Math.round(open * Math.min(1.0D, d));
                    edits.add(cell(cx + ax, cy + ay, cz + az), due, PrimordialCell.of(PrimordialCell.CUSTOM, kind));
                }
            }
        }
    }

    private void roots(PrimordialEdits.Builder edits, MovingGround.Heights ground, int i, int x, int z) {
        double turn = ApexNoise.roll(i, 6, 21, seed) * Math.PI * 2.0D;
        int run = (int) (duration * ROOT_SHARE);
        for (int line = 0; line < ROOT_LINES; line++) {
            double bearing = turn + line * Math.PI * 2.0D / ROOT_LINES;
            int length = 10 + (int) (ApexNoise.roll(i, line, 51, seed) * 9.0D);
            rootLine(edits, ground, x, z, bearing, 2, length, run, line * 5 + i * 31);
        }
    }

    /** A root line over the ground from a foot, wandering as it runs out; knotted every few blocks. */
    private void rootLine(PrimordialEdits.Builder edits, MovingGround.Heights ground, int x, int z, double bearing, int from, int length, int run, int salt) {
        for (int j = from; j < from + length; j++) {
            double wander = 0.6D * (ApexNoise.value(j / 4.0D, salt, seed ^ 0x2007L, 0) - 0.5D);
            double b = bearing + wander;
            int rx = x + (int) Math.round(Math.cos(b) * j);
            int rz = z + (int) Math.round(Math.sin(b) * j);
            int top = ground.top(rx, rz);
            int due = (int) Math.round(run * (double) (j - from) / length);
            edits.add(cell(rx, top - 1, rz), due, PrimordialCell.of(PrimordialCell.CUSTOM, ROOT_GROUND));
            if (j % 4 == 0 && j - from < length * 0.7D) {
                edits.add(cell(rx, top, rz), due + 2, PrimordialCell.of(PrimordialCell.CUSTOM, ROOT));
            }
        }
    }

    /** Whether a place is under a crown - an ordinary tree's or the world tree's - once that crown has opened. */
    public boolean underCrown(double dx, double dz, double t) {
        double open = opened(t);
        if (open <= 0.0D) {
            return false;
        }
        if (Math.hypot(dx, dz) < giantCrown * 1.3D * open) {
            return true;
        }
        for (int i = 0; i < count; i++) {
            if (Math.hypot(dx - tx[i], dz - tz[i]) < crown[i] * open) {
                return true;
            }
        }
        return false;
    }
}
