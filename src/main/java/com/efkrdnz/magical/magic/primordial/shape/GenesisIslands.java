package com.efkrdnz.magical.magic.primordial.shape;

import com.efkrdnz.magical.magic.apex.ApexNoise;
import com.efkrdnz.magical.magic.primordial.PrimordialEdits;
import java.util.Arrays;
import net.minecraft.core.BlockPos;

/**
 * Genesis's Archipelago: the land breaks into islands that tear loose one after another and rise into
 * the sky, each with whatever stands on it, and stay there, leaving pits where they stood. Pure, and a
 * {@link MovingGround}, so the server's lifting and carrying ({@code GroundLift}), each client's moving
 * mesh and the client that carries its own player all read the same islands.
 *
 * <p>An island is a disc with a ragged edge, its ground taken down to a cone under it (deepest at its
 * middle), so what hangs in the sky is a floating island and what is left below is a crater. It rises
 * over {@link #RISE_TICKS}, eased, rocking a little, then bobs, each bob smaller, and is written back
 * exactly {@link #landing} blocks up at {@link #landAt}.
 */
public final class GenesisIslands implements MovingGround {
    /** How long before its lift a client copies an island. */
    public static final int LEAD = 40;
    /** Ticks before its lift an island's ground starts being taken out from under its drawing. */
    public static final int PRELIFT = 20;
    /** The first island tears loose this long into the law, so its copy is baked well before. */
    public static final int FIRST = 20;
    /** Ticks between one island tearing loose and the next. */
    public static final int STAGGER = 5;
    public static final int RISE_TICKS = 90;
    /** Ticks an island bobs before it is written in the sky. */
    public static final int HANG = 60;
    /** How high above its own ground an island takes what stands on it, at most. */
    public static final int CAP_UP = 28;
    private static final int TRIES = 2000;
    private static final double BOB = 0.7D;
    private static final double SWAY = 0.025D;

    private final int count;
    private final double[] cx;
    private final double[] cz;
    private final double[] size;
    private final double[] depth;
    private final int[] rise;
    private final int[] order;
    private final long seed;
    private final double reach;

    private GenesisIslands(double radius, long seed) {
        double disc = Math.max(16.0D, radius);
        this.seed = seed;
        double scale = Math.max(0.5D, Math.min(1.6D, disc / 90.0D));
        int wanted = (int) Math.max(8, Math.round(disc * disc / 120.0D));
        double[] x = new double[wanted];
        double[] z = new double[wanted];
        double[] s = new double[wanted];
        int placed = 0;
        for (int i = 0; i < TRIES && placed < wanted; i++) {
            // Mostly middling islands, a few great ones: the size roll is skewed toward the small end.
            double r = (5.0D + 10.0D * Math.pow(ApexNoise.roll(i, 0, 11, seed), 1.5D)) * scale;
            double angle = ApexNoise.roll(i, 1, 11, seed) * Math.PI * 2.0D;
            double out = Math.sqrt(ApexNoise.roll(i, 2, 11, seed)) * (disc * 0.95D - r);
            double px = Math.cos(angle) * out;
            double pz = Math.sin(angle) * out;
            boolean clear = true;
            for (int j = 0; j < placed && clear; j++) {
                clear = Math.hypot(px - x[j], pz - z[j]) >= (r + s[j]) * 1.15D + 2.0D;
            }
            if (clear) {
                x[placed] = px;
                z[placed] = pz;
                s[placed] = r;
                placed++;
            }
        }
        this.count = placed;
        this.cx = Arrays.copyOf(x, placed);
        this.cz = Arrays.copyOf(z, placed);
        this.size = Arrays.copyOf(s, placed);
        this.depth = new double[placed];
        this.rise = new int[placed];
        this.order = new int[placed];
        double far = 0.0D;
        for (int i = 0; i < placed; i++) {
            depth[i] = 8.0D + 14.0D * ApexNoise.roll(i, 3, 11, seed) + size[i] * 0.6D;
            rise[i] = 35 + (int) Math.round(55.0D * ApexNoise.roll(i, 4, 11, seed));
            far = Math.max(far, Math.hypot(cx[i], cz[i]) + size[i] * 1.2D);
        }
        // The islands tear loose nearest the middle first, so the land breaks up outward.
        Integer[] byDistance = new Integer[placed];
        for (int i = 0; i < placed; i++) {
            byDistance[i] = i;
        }
        Arrays.sort(byDistance, (a, b) -> Double.compare(Math.hypot(cx[a], cz[a]), Math.hypot(cx[b], cz[b])));
        for (int i = 0; i < placed; i++) {
            order[byDistance[i]] = i;
        }
        this.reach = far + 1.0D;
    }

    public static GenesisIslands of(double radius, double angle) {
        return new GenesisIslands(radius, Double.doubleToLongBits(angle) * 0x9E3779B97F4A7C15L ^ 0xA2C41L);
    }

    @Override
    public int pieces() {
        return count;
    }

    /** How far an island's edge reaches from its middle along a bearing: ragged, never round. */
    public double edge(int p, double bearing) {
        double turn = bearing / (Math.PI * 2.0D) + 0.5D;
        return size[p] * (0.8D + 0.4D * ApexNoise.value(turn * 6.0D, p * 3.0D, seed ^ 12L, 6));
    }

    @Override
    public int pieceAt(double dx, double dz) {
        for (int p = 0; p < count; p++) {
            double ox = dx - cx[p];
            double oz = dz - cz[p];
            double d2 = ox * ox + oz * oz;
            double most = size[p] * 1.2D;
            // Squared first: this runs for every island on every column a client copies and every
            // body the server carries, and the island is nearly always too far for the ragged edge.
            if (d2 <= most * most && Math.sqrt(d2) < edge(p, Math.atan2(oz, ox))) {
                return p;
            }
        }
        return -1;
    }

    @Override
    public double reach(int piece) {
        return size[piece] * 1.2D;
    }

    @Override
    public int prelift() {
        return PRELIFT;
    }

    /** How far below the aim an island is taken at a place on it: deepest under its middle. */
    public double underside(int p, double dx, double dz) {
        double ox = dx - cx[p];
        double oz = dz - cz[p];
        double k = Math.min(1.0D, Math.hypot(ox, oz) / edge(p, Math.atan2(oz, ox)));
        return 2.0D + depth[p] * Math.pow(1.0D - k, 1.2D);
    }

    @Override
    public int liftAt(int piece) {
        return FIRST + order[piece] * STAGGER;
    }

    @Override
    public int landAt(int piece) {
        return liftAt(piece) + RISE_TICKS + HANG;
    }

    @Override
    public int landing(int piece) {
        return rise[piece];
    }

    @Override
    public int lead() {
        return LEAD;
    }

    @Override
    public double extent() {
        return reach;
    }

    public int length() {
        int last = 0;
        for (int p = 0; p < count; p++) {
            last = Math.max(last, landAt(p));
        }
        return last + 40;
    }

    @Override
    public double dy(int piece, double t) {
        double since = t - liftAt(piece);
        if (since <= 0.0D) {
            return 0.0D;
        }
        if (t >= landAt(piece)) {
            return rise[piece];
        }
        if (since < RISE_TICKS) {
            double u = since / RISE_TICKS;
            return rise[piece] * u * u * (3.0D - 2.0D * u);
        }
        double s = (since - RISE_TICKS) / HANG;
        return rise[piece] + BOB * Math.sin(s * Math.PI * 4.0D) * (1.0D - s);
    }

    /** Rocking that swells while the island climbs and dies away before it is written, never there at either end. */
    private double sway(int piece, double t, double phase) {
        double since = t - liftAt(piece);
        double total = RISE_TICKS + HANG;
        if (since <= 0.0D || since >= total) {
            return 0.0D;
        }
        double bell = Math.sin(Math.PI * since / total);
        return SWAY * bell * Math.sin(since * 0.09D + phase + piece * 1.7D);
    }

    @Override
    public double tiltX(int piece, double t) {
        return sway(piece, t, 0.0D);
    }

    @Override
    public double tiltZ(int piece, double t) {
        return sway(piece, t, 2.1D);
    }

    @Override
    public double centreX(int piece) {
        return cx[piece];
    }

    @Override
    public double centreZ(int piece) {
        return cz[piece];
    }

    public double size(int piece) {
        return size[piece];
    }

    @Override
    public double pieceReach() {
        double most = 0.0D;
        for (double s : size) {
            most = Math.max(most, s * 1.2D);
        }
        return most;
    }

    @Override
    public int topOf(Heights heights, int x, int z, int oy) {
        return Math.min(heights.top(x, z) - 1, oy + CAP_UP);
    }

    @Override
    public int bottomOf(int top, int oy, double dx, double dz) {
        int p = pieceAt(dx, dz);
        return p < 0 ? top + 1 : oy - (int) Math.round(underside(p, dx, dz));
    }

    /** Every block of every island, taken up as it tears loose and written back in the sky. Geometric only. */
    public PrimordialEdits plan(Heights surface, int ox, int oy, int oz, int cap) {
        PrimordialEdits.Builder edits = PrimordialEdits.builder().cap(cap);
        int r = (int) Math.ceil(reach);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int p = pieceAt(dx, dz);
                if (p < 0) {
                    continue;
                }
                int x = ox + dx;
                int z = oz + dz;
                int top = topOf(surface, x, z, oy);
                int bottom = bottomOf(top, oy, dx, dz);
                if (bottom <= top) {
                    planColumn(edits, p, dx, dz, x, z, bottom, top);
                }
            }
        }
        return edits.build();
    }

    /** The middle of an island's ground, for sounds and dust. */
    public BlockPos middle(int piece, int ox, int oy, int oz) {
        return new BlockPos(ox + (int) Math.round(cx[piece]), oy, oz + (int) Math.round(cz[piece]));
    }
}
