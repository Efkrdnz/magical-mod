package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.apex.ApexNoise;
import com.efkrdnz.magical.magic.primordial.PrimordialCell;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

/**
 * Genesis's Spire, as a field: the ground round the aim is swept flat - trees, plants and every hump above
 * the aim's height taken away, running out from the middle - and then stone needles burst out of it.
 *
 * <ul>
 *   <li><b>The great spire</b> climbs at the aim to the build limit ({@link GenesisShape}'s Spire form).</li>
 *   <li><b>Stab needles</b> come up first and fast, one under every group of bodies standing in the field
 *       when the law began: bodies within {@link #CLUSTER} of each other share one, widened to take them
 *       all, so a crowd is run through by a single spike rather than a thicket of thin ones.</li>
 *   <li><b>The field</b>: needles of every height over the rest of the ground, never nearer each other than
 *       {@link #GAP} blocks of open ground, erupting from the middle outward, each leaning a little.</li>
 * </ul>
 *
 * <p>Built on the server from where the bodies stood; clients see the needles as blocks and the law's
 * particles, so nothing here is synced. Offsets are blocks from the aim's block corner.
 */
public final class GenesisNeedles {
    /** The sweep reaches the edge of the field this many ticks into the law. */
    public static final int FLATTEN_TICKS = 12;
    /** The stab needles burst up at this tick and take this long to reach their height. */
    public static final int STAB_AT = 16;
    public static final int STAB_RISE = 5;
    /** The field starts erupting at the middle at this tick and reaches its edge this long after. */
    public static final int FIELD_FROM = 26;
    public static final int FIELD_SPREAD = 110;
    /** Open ground kept between any two needles. */
    public static final double GAP = 5.0D;
    /** Bodies this close together share one stab needle. */
    public static final double CLUSTER = 5.0D;
    /** The sweep reaches this far past the field, blending back into the untouched ground. */
    public static final double FLATTEN_PAST = 8.0D;
    public static final double STAB_MIN = 2.2D;
    /** The bottom layers of a needle flare out into the ground. */
    private static final int FLARE = 4;
    public static final double STAB_MAX = 5.5D;
    private static final int TRIES = 3000;
    private static final int MAX_CUT = 32;
    private static final int SWEEP_LAYERS_PER_TICK = 10;
    private static final int SETTLE = 40;

    /**
     * One needle: where it stands, how wide and tall, when it erupts, and how far its tip leans off its foot
     * ({@code leanX}, {@code leanZ}, in blocks) - a bend that grows with the square of the height, so the
     * foot stands straight out of the ground and only the upper reach curves.
     */
    public record Needle(double x, double z, double radius, int height, int start, int rise, double leanX, double leanZ, boolean stab) {
        public int end() {
            return start + rise;
        }

        private double bend(int k) {
            double s = (double) k / height;
            return s * s;
        }

        /** The middle of layer {@code k}, bending away from the foot as it climbs. */
        public double centreX(int k) {
            return x + leanX * bend(k);
        }

        public double centreZ(int k) {
            return z + leanZ * bend(k);
        }

        /** How wide layer {@code k} is: flared at the foot, tapering hard to a point at the tip. */
        public double section(int k) {
            double s = Math.max(0.0D, 1.0D - (double) k / height);
            double flare = k < FLARE ? 0.45D * (FLARE - k) : 0.0D;
            return radius * Math.pow(s, 1.35D) + flare;
        }

        /** The tick layer {@code k} is laid: fast at the foot, slowing to the tip. */
        public int due(int k) {
            double v = Math.min(1.0D, (k + 1.0D) / height);
            return start + (int) Math.ceil(rise * (1.0D - Math.sqrt(1.0D - v)));
        }

        /** How far up its height the needle has grown at {@code t}, 0..1. */
        public double grown(double t) {
            double u = t <= start ? 0.0D : t >= end() ? 1.0D : (t - start) / rise;
            return 1.0D - (1.0D - u) * (1.0D - u);
        }
    }

    private final GenesisShape spire;
    private final double field;
    private final long seed;
    /** No needle grows within this of a spared place (the caster). */
    public static final double SPARED = 3.5D;
    private final List<Needle> needles = new ArrayList<>();
    private final List<double[]> spared;

    private GenesisNeedles(GenesisShape spire, double field, List<double[]> bodies, List<double[]> spared) {
        this.spire = spire;
        this.field = fieldFor(spire.radius(), field);
        this.seed = spire.seed() ^ 0x5717EL;
        this.spared = spared;
        stabs(bodies);
        scatter();
    }

    /**
     * A field round {@code spire} reaching {@code field} blocks out, with stab needles under {@code bodies}
     * and nothing at all within {@link #SPARED} of {@code spared} (both {x, z} offsets from the aim's corner).
     */
    public static GenesisNeedles of(GenesisShape spire, double field, List<double[]> bodies, List<double[]> spared) {
        return new GenesisNeedles(spire, field, bodies, spared);
    }

    /** How far the needles reach for a cast of {@code radius}, never so small the great spire has no field round it. */
    public static double fieldFor(double spireRadius, double radius) {
        return Math.max(spireRadius + 16.0D, radius);
    }

    /** How far the sweep reaches for a cast of {@code radius}; the same on the server and every client. */
    public static double extentFor(double spireRadius, double radius) {
        return fieldFor(spireRadius, radius) + FLATTEN_PAST;
    }

    /** How long the field takes, whatever stands in it: the last needle cannot start later than this. */
    public static int lengthFor(int spireRise) {
        return Math.max(STAB_AT + spireRise, FIELD_FROM + FIELD_SPREAD + 12 + 22) + SETTLE;
    }

    public List<Needle> needles() {
        return needles;
    }

    public GenesisShape spire() {
        return spire;
    }

    public double field() {
        return field;
    }

    public double extent() {
        return extentFor(spire.radius(), field);
    }

    public int length() {
        return lengthFor(spire.rise());
    }

    /** Groups the bodies and puts one needle under each group, wide enough to take every body in it. */
    private void stabs(List<double[]> bodies) {
        boolean[] taken = new boolean[bodies.size()];
        for (int i = 0; i < bodies.size(); i++) {
            double[] b = bodies.get(i);
            double r = Math.hypot(b[0], b[1]);
            if (taken[i] || r > field || r < spire.radius() + 3.0D || nearSpared(b[0], b[1], 0.0D)) {
                continue;
            }
            List<double[]> group = new ArrayList<>();
            for (int j = i; j < bodies.size(); j++) {
                double[] o = bodies.get(j);
                double away = Math.hypot(o[0], o[1]);
                if (!taken[j] && away <= field && away >= spire.radius() + 3.0D && !nearSpared(o[0], o[1], 0.0D)
                        && Math.hypot(o[0] - b[0], o[1] - b[1]) <= CLUSTER) {
                    taken[j] = true;
                    group.add(o);
                }
            }
            double cx = 0.0D;
            double cz = 0.0D;
            for (double[] o : group) {
                cx += o[0];
                cz += o[1];
            }
            cx /= group.size();
            cz /= group.size();
            double spread = 0.0D;
            for (double[] o : group) {
                spread = Math.max(spread, Math.hypot(o[0] - cx, o[1] - cz));
            }
            double radius = Math.min(STAB_MAX, Math.max(STAB_MIN, spread + 1.8D));
            // A stab never runs through the caster: it narrows to keep off them, down to the thinnest a stab may be.
            radius = Math.max(STAB_MIN, Math.min(radius, spareRoom(cx, cz)));
            int height = 18 + (int) Math.round(radius * 4.0D);
            // Stabs never refuse: a crowd too close to another crowd is run through regardless of the gap.
            needles.add(new Needle(cx, cz, radius, height, STAB_AT, STAB_RISE, 0.0D, 0.0D, true));
        }
    }

    /** The rest of the field: needles of every size, never crowding, erupting from the middle outward. */
    private void scatter() {
        int wanted = (int) Math.round(field * field / 52.0D);
        int placed = 0;
        double inner = spire.radius() + 4.0D;
        for (int i = 0; i < TRIES && placed < wanted; i++) {
            double angle = ApexNoise.roll(i, 0, 61, seed) * Math.PI * 2.0D;
            double out = inner + Math.sqrt(ApexNoise.roll(i, 1, 61, seed)) * (field - inner);
            double x = Math.floor(Math.cos(angle) * out) + 0.5D;
            double z = Math.floor(Math.sin(angle) * out) + 0.5D;
            double size = ApexNoise.roll(i, 2, 61, seed);
            double radius = 2.0D + 3.2D * Math.pow(size, 1.3D);
            if (!clear(x, z, radius)) {
                continue;
            }
            double share = out / field;
            int height = (int) Math.round((14.0D + 52.0D * ApexNoise.roll(i, 3, 61, seed)) * (1.15D - 0.5D * share) + radius * 4.0D);
            int start = FIELD_FROM + (int) Math.round(FIELD_SPREAD * share) + (int) (ApexNoise.roll(i, 4, 61, seed) * 12.0D);
            int rise = 10 + (int) (ApexNoise.roll(i, 5, 61, seed) * 12.0D);
            // Leaning away from the great spire, more the further out: the field opens like a crown of thorns.
            double lean = height * (0.04D + 0.1D * share) * ApexNoise.roll(i, 6, 61, seed);
            double bearing = angle + 0.9D * (ApexNoise.roll(i, 7, 61, seed) - 0.5D);
            needles.add(new Needle(x, z, radius, height, start, rise, Math.cos(bearing) * lean, Math.sin(bearing) * lean, false));
            placed++;
        }
    }

    private boolean nearSpared(double x, double z, double radius) {
        for (double[] s : spared) {
            if (Math.hypot(x - s[0], z - s[1]) < radius + SPARED) {
                return true;
            }
        }
        return false;
    }

    private double spareRoom(double x, double z) {
        double room = Double.MAX_VALUE;
        for (double[] s : spared) {
            room = Math.min(room, Math.hypot(x - s[0], z - s[1]) - SPARED);
        }
        return room;
    }

    /** Whether a needle there would keep its gap from the great spire, every needle already placed and every spared place. */
    private boolean clear(double x, double z, double radius) {
        if (Math.hypot(x, z) < spire.radius() + radius + GAP || nearSpared(x, z, radius)) {
            return false;
        }
        for (Needle n : needles) {
            if (Math.hypot(x - n.x(), z - n.z()) < radius + n.radius() + GAP) {
                return false;
            }
        }
        return true;
    }

    /** Where the swept ground stands over a column whose soil starts at {@code base}: the aim's height inside, blending out past the field. */
    public int swept(int base, int oy, double dx, double dz) {
        if (base <= oy) {
            return base;
        }
        double past = (Math.hypot(dx, dz) - field) / FLATTEN_PAST;
        if (past >= 1.0D) {
            return base;
        }
        double keep = past <= 0.0D ? 0.0D : past * past * (3.0D - 2.0D * past);
        return Math.max(base - MAX_CUT, oy + (int) Math.round((base - oy) * keep));
    }

    /** The tick the sweep reaches a column {@code d} blocks out. */
    public int sweptAt(double d) {
        return (int) Math.round(FLATTEN_TICKS * Math.min(1.0D, d / extent()));
    }

    /**
     * The sweep, then the great spire and every needle, in the order they are laid. {@code ground} is each
     * column's first free block over its soil, {@code surface} over everything on it. Geometric only.
     */
    public PrimordialEdits plan(MovingGround.Heights ground, MovingGround.Heights surface, int ox, int oy, int oz, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int r = (int) Math.ceil(extent());
        int size = r * 2 + 1;
        int[] flat = new int[size * size];
        int clear = PrimordialCell.of(PrimordialCell.CUSTOM, GenesisShape.CLEAR);
        int cut = PrimordialCell.of(PrimordialCell.CUSTOM, GenesisShape.CUT);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int x = ox + dx;
                int z = oz + dz;
                double d = Math.hypot(dx + 0.5D, dz + 0.5D);
                int base = ground.top(x, z);
                int i = (dx + r) * size + dz + r;
                if (d > extent()) {
                    flat[i] = base;
                    continue;
                }
                flat[i] = swept(base, oy, dx + 0.5D, dz + 0.5D);
                int from = sweptAt(d);
                int top = surface.top(x, z);
                for (int y = top - 1; y >= base; y--) {
                    edits.add(BlockPos.asLong(x, y, z), from + (top - 1 - y) / SWEEP_LAYERS_PER_TICK, clear);
                }
                for (int y = base - 1; y >= flat[i]; y--) {
                    edits.add(BlockPos.asLong(x, y, z), from + (base - 1 - y) / SWEEP_LAYERS_PER_TICK, cut);
                }
            }
        }
        MovingGround.Heights swept = (x, z) -> {
            int dx = x - ox;
            int dz = z - oz;
            return Math.abs(dx) > r || Math.abs(dz) > r ? oy : flat[(dx + r) * size + dz + r];
        };
        greatSpire(edits, swept, ox, oy, oz);
        for (Needle n : needles) {
            needle(edits, n, swept, ox, oz);
        }
        return edits.build();
    }

    /** The great spire, held back until the sweep has passed under it. */
    private void greatSpire(PrimordialEdits.Builder edits, MovingGround.Heights swept, int ox, int oy, int oz) {
        int r = (int) Math.ceil(spire.extent());
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int x = ox + dx;
                int z = oz + dz;
                int base = swept.top(x, z);
                int n = spire.target(base, oy, dx, dz) - base;
                for (int k = 0; k < n; k++) {
                    int y = base + k;
                    int due = STAB_AT + spire.due(k, n);
                    edits.add(BlockPos.asLong(x, y, z), due, PrimordialCell.of(PrimordialCell.CUSTOM, spire.stratum(x, y, z, oy)));
                }
            }
        }
    }

    /** One needle, a layer at a time from its foot, each layer a ragged disc round its leaning middle. */
    private void needle(PrimordialEdits.Builder edits, Needle n, MovingGround.Heights swept, int ox, int oz) {
        int footX = (int) Math.floor(n.x());
        int footZ = (int) Math.floor(n.z());
        int base = swept.top(ox + footX, oz + footZ);
        double drift = Math.max(Math.abs(n.leanX()), Math.abs(n.leanZ()));
        int reach = (int) Math.ceil(n.radius() + FLARE * 0.45D + drift + 1.0D);
        for (int k = 0; k < n.height(); k++) {
            double cx = n.centreX(k);
            double cz = n.centreZ(k);
            double section = n.section(k);
            int due = n.due(k);
            int y = base + k;
            int midX = (int) Math.floor(cx);
            int midZ = (int) Math.floor(cz);
            for (int dx = footX - reach; dx <= footX + reach; dx++) {
                for (int dz = footZ - reach; dz <= footZ + reach; dz++) {
                    double ax = dx + 0.5D - cx;
                    double az = dz + 0.5D - cz;
                    double d = Math.hypot(ax, az);
                    // Fluted rather than speckled: the edge folds in and out round the needle and drifts up it.
                    double turn = (Math.atan2(az, ax) / (Math.PI * 2.0D) + 0.5D) * 5.0D;
                    double rag = 0.6D * (ApexNoise.value(turn, k / 5.0D + n.x(), seed ^ 5L, 5) - 0.5D);
                    if (d > section + rag && !(dx == midX && dz == midZ)) {
                        continue;
                    }
                    int x = ox + dx;
                    int z = oz + dz;
                    int code = rock(n, k, x, y, z);
                    edits.add(BlockPos.asLong(x, y, z), due, PrimordialCell.of(PrimordialCell.CUSTOM, code));
                    if (k == 0) {
                        // The foot reaches down to the ground under it wherever the sweep left a dip.
                        int floor = swept.top(x, z);
                        for (int fill = y - 1; fill >= Math.max(floor, y - 6); fill--) {
                            edits.add(BlockPos.asLong(x, fill, z), due, PrimordialCell.of(PrimordialCell.CUSTOM, code));
                        }
                    }
                }
            }
        }
    }

    private int rock(Needle n, int k, int x, int y, int z) {
        if ((double) k / n.height() > 0.9D) {
            return GenesisShape.OBSIDIAN;
        }
        double roll = ApexNoise.roll(x, y, z, seed ^ 3L);
        double streak = ApexNoise.value(x * 0.6D, y / 9.0D + z * 0.6D, seed ^ 4L, 0);
        return streak > 0.6D ? GenesisShape.BASALT : roll < 0.15D ? GenesisShape.BLACKSTONE : GenesisShape.DEEPSLATE;
    }
}
